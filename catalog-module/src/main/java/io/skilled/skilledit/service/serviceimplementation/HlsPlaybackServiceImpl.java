package io.skilled.skilledit.service.serviceimplementation;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import io.skilled.skilledit.access.CourseAccessPolicy;
import io.skilled.skilledit.domain.Course;
import io.skilled.skilledit.domain.Lesson;
import io.skilled.skilledit.exception.LessonNotFoundException;
import io.skilled.skilledit.properties.GcpStorageProperties;
import io.skilled.skilledit.repository.LessonRepository;
import io.skilled.skilledit.service.serviceinterface.HlsPlaybackService;
import io.skilled.skilledit.service.serviceinterface.VideoStorageService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
public class HlsPlaybackServiceImpl implements HlsPlaybackService {

    static final long MAX_CACHED_PLAYLISTS = 5_000;

    private static final Pattern URI_ATTRIBUTE = Pattern.compile("URI=\"([^\"]*)\"");

    private final LessonRepository lessonRepository;
    private final VideoStorageService videoStorageService;
    private final CourseAccessPolicy courseAccessPolicy;

    /**
     * Rendered playlists keyed by lessonId:path, shared by every viewer. Signed URLs inside last
     * read-url-duration-minutes, so the TTL must stay well below that.
     */
    private final Cache<String, String> playlistCache;

    public HlsPlaybackServiceImpl(LessonRepository lessonRepository,
                                  VideoStorageService videoStorageService,
                                  CourseAccessPolicy courseAccessPolicy,
                                  GcpStorageProperties gcpStorageProperties) {
        this.lessonRepository = lessonRepository;
        this.videoStorageService = videoStorageService;
        this.courseAccessPolicy = courseAccessPolicy;

        GcpStorageProperties.StorageConfig storage = gcpStorageProperties.getStorage();
        if (storage.getHlsPlaylistCacheMinutes() >= storage.getReadUrlDurationMinutes()) {
            throw new IllegalStateException("gcp.storage.hls-playlist-cache-minutes must be lower than "
                    + "gcp.storage.read-url-duration-minutes, or cached playlists would hand out expired URLs");
        }
        this.playlistCache = Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(storage.getHlsPlaylistCacheMinutes()))
                .maximumSize(MAX_CACHED_PLAYLISTS)
                .build();
    }

    @Override
    public String renderPlaylist(UUID lessonId, String relativePath, @Nullable UUID userId) {
        String path = validatePlaylistPath(relativePath);
        // Checked on every request, before the cache: the cache is shared by all viewers of the lesson.
        Lesson lesson = lessonRepository.findWithCourseByLessonId(lessonId)
                .orElseThrow(() -> new LessonNotFoundException(lessonId));
        Course course = lesson.getSection().getCourse();
        courseAccessPolicy.requireCanStream(course, lesson, userId);
        // get(key, loader) runs the loader once per key: a burst of viewers signs a playlist only once.
        // Exceptions are not cached, so a lesson that becomes READY later is picked up on the next call.
        return playlistCache.get(lessonId + ":" + path, key -> load(lesson, path));
    }

    private String load(Lesson lesson, String path) {
        UUID lessonId = lesson.getLessonId();
        if (!HlsPlaybackService.isPlayable(lesson)) {
            throw new LessonNotFoundException(lessonId);
        }

        String manifestKey = lesson.getHlsManifestUrl();
        String baseDir = manifestKey.substring(0, manifestKey.lastIndexOf('/') + 1);
        String playlistKey = baseDir + path;
        String playlistDir = playlistKey.substring(0, playlistKey.lastIndexOf('/') + 1);

        String source = new String(videoStorageService.readHlsObject(playlistKey), StandardCharsets.UTF_8);
        String rendered = rewrite(source, playlistDir, baseDir);
        log.debug("Rendered HLS playlist {} for lesson {}", playlistKey, lessonId);
        return rendered;
    }

    private String rewrite(String playlist, String playlistDir, String baseDir) {
        StringBuilder out = new StringBuilder(playlist.length() * 2);
        for (String line : playlist.split("\r?\n", -1)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                out.append(line);
            } else if (trimmed.startsWith("#")) {
                out.append(rewriteUriAttributes(line, playlistDir, baseDir));
            } else {
                out.append(rewriteUri(trimmed, playlistDir, baseDir));
            }
            out.append('\n');
        }
        // split(..., -1) leaves a trailing empty element; drop the extra newline it adds
        out.setLength(out.length() - 1);
        return out.toString();
    }

    private String rewriteUriAttributes(String tagLine, String playlistDir, String baseDir) {
        Matcher matcher = URI_ATTRIBUTE.matcher(tagLine);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String replaced = rewriteUri(matcher.group(1), playlistDir, baseDir);
            matcher.appendReplacement(out, Matcher.quoteReplacement("URI=\"" + replaced + "\""));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /** Playlists stay relative (they resolve back to this proxy); everything else is signed. */
    private String rewriteUri(String uri, String playlistDir, String baseDir) {
        if (isAbsolute(uri) || pathPart(uri).endsWith(".m3u8")) {
            return uri;
        }
        String objectKey = resolve(playlistDir, pathPart(uri));
        if (!objectKey.startsWith(baseDir)) {
            throw new IllegalStateException("HLS playlist links outside its lesson folder: " + uri);
        }
        return videoStorageService.signHlsReadUrl(objectKey);
    }

    /** Validates the path asked for by the player: a .m3u8 inside the lesson's folder. */
    static String validatePlaylistPath(String relativePath) {
        String path = relativePath == null ? "" : relativePath;
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        if (path.isBlank() || path.contains("..") || path.contains("\\") || path.contains("//")
                || !path.endsWith(".m3u8")) {
            throw new IllegalArgumentException("Invalid HLS playlist path: " + relativePath);
        }
        return path;
    }

    /** Joins a relative link to a folder key, applying "." and ".." segments. */
    static String resolve(String dir, String relative) {
        Deque<String> parts = new ArrayDeque<>();
        for (String part : (dir + relative).split("/")) {
            if (part.isEmpty() || part.equals(".")) {
                continue;
            }
            if (part.equals("..")) {
                if (!parts.isEmpty()) {
                    parts.removeLast();
                }
            } else {
                parts.addLast(part);
            }
        }
        return String.join("/", parts);
    }

    private static boolean isAbsolute(String uri) {
        return uri.startsWith("http://") || uri.startsWith("https://") || uri.startsWith("data:")
                || uri.startsWith("skd:");
    }

    /** Drops any query or fragment the worker may have added. */
    private static String pathPart(String uri) {
        int cut = uri.length();
        int query = uri.indexOf('?');
        int fragment = uri.indexOf('#');
        if (query >= 0) cut = Math.min(cut, query);
        if (fragment >= 0) cut = Math.min(cut, fragment);
        return uri.substring(0, cut);
    }
}
