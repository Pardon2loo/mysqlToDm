package ly.dms.dm;


import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = {"ly.dms.dm.*","com.ly.*"})
@MapperScan("com.ly.mp")
@EnableAsync
@EnableScheduling
public class Application {


    public static void main(String[] args) {
        System.setProperty("spring.profiles.active", "dev");
        SpringApplication.run(Application.class, args);
        System.out.println("启动成功");

    }
}
