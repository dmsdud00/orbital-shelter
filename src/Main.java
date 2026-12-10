import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== 궤도 대피소 매니저 환경 테스트 ===");
        System.out.println("Java 버전: " + System.getProperty("java.version"));
        System.out.println("기본 인코딩: " + StandardCharsets.UTF_8);
        System.out.println("현재 작업 경로: " + Path.of("").toAbsolutePath());
    }
}