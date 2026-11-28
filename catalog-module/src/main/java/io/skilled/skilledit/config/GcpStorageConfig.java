package io.skilled.skilledit.config;

import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import io.skilled.skilledit.properties.GcpStorageProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class GcpStorageConfig {

    private final GcpStorageProperties gcpStorageProperties;

    @Bean
    public Storage googleCloudStorage() throws IOException {
        Resource keyResource = gcpStorageProperties.getStorage().getCredentialsLocation();
        if (!keyResource.exists()){
            throw new FileNotFoundException(
                    "GCP service Account json key not found at: " + keyResource.getDescription()
            );
        }

        try(InputStream inputStream = keyResource.getInputStream()){
            ServiceAccountCredentials credentials = ServiceAccountCredentials.fromStream(inputStream);
            log.info("Initialise GCP storage for project '{}' using service account '{}' ", gcpStorageProperties.getProjectId(), credentials);

            return StorageOptions.newBuilder()
                    .setProjectId(gcpStorageProperties.getProjectId())
                    .setCredentials(credentials)
                    .build()
                    .getService();
        }
    }

}