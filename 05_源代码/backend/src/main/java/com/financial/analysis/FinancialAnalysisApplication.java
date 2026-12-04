package com.financial.analysis;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import java.awt.Desktop;
import java.net.URI;

@SpringBootApplication
@MapperScan("com.financial.analysis.mapper")
public class FinancialAnalysisApplication {

    public static void main(String[] args) {
        SpringApplication.run(FinancialAnalysisApplication.class, args);
    }

    /**
     * 启动完成后自动打开浏览器首页，便于双击 exe 一键使用。
     */
    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI("http://127.0.0.1:8080"));
            }
        } catch (Exception ignored) {
            // 打不开浏览器不影响服务运行
        }
    }
}
