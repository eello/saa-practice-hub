package site.eello.sph.infra.aws.s3;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

public class S3Util {
    private static final S3Client s3Client = S3Client.builder()
            .region(Region.AP_NORTHEAST_2) // 서울 리전 예시
            .build();

    public static S3Client getClient() {
        return s3Client;
    }
}