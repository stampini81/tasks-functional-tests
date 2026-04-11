package br.ce.wcaquino.tasks.prod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;

public class HealthCheckTest {

    private static final String BASE_URL = System.getProperty("tasks.frontend.url", "http://host.docker.internal:8001/tasks/");
    private static final String GRID_URL = System.getProperty("selenium.grid.url", "http://localhost:4444");
    private static final String BROWSER = System.getProperty("selenium.browser", "chrome");

    private WebDriver driver;

    @BeforeClass
    public static void validarAmbiente() {
        Assume.assumeTrue("A aplicacao tasks nao esta disponivel para o health check.", paginaDisponivel(BASE_URL));
    }

    @Before
    public void setup() {
        driver = criarDriverRemoto();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        driver.navigate().to(BASE_URL);
    }

    @After
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    public void deveValidarHomeDaAplicacaoEmProducao() {
        assertEquals("Tasks", driver.getTitle());
        assertEquals("Tasks", driver.findElement(By.tagName("h1")).getText());
        assertTrue(driver.findElement(By.id("addTodo")).isDisplayed());

        if (elementoExiste(By.id("version"))) {
            assertTrue(driver.findElement(By.id("version")).getText().startsWith("build"));
        }
    }

    private WebDriver criarDriverRemoto() {
        try {
            switch (BROWSER.toLowerCase()) {
            case "edge":
                EdgeOptions edgeOptions = new EdgeOptions();
                edgeOptions.addArguments("--start-maximized");
                return new RemoteWebDriver(new URL(GRID_URL), edgeOptions);
            case "firefox":
                FirefoxOptions firefoxOptions = new FirefoxOptions();
                firefoxOptions.addArguments("--width=1920");
                firefoxOptions.addArguments("--height=1080");
                return new RemoteWebDriver(new URL(GRID_URL), firefoxOptions);
            case "chrome":
                ChromeOptions chromeOptions = new ChromeOptions();
                chromeOptions.addArguments("--start-maximized");
                return new RemoteWebDriver(new URL(GRID_URL), chromeOptions);
            default:
                throw new IllegalArgumentException("Browser nao suportado para o Grid: " + BROWSER);
            }
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("URL do Selenium Grid invalida: " + GRID_URL, e);
        }
    }

    private boolean elementoExiste(By by) {
        try {
            return driver.findElement(by).isDisplayed();
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private static boolean paginaDisponivel(String url) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setConnectTimeout(3000);
            connection.setReadTimeout(3000);
            connection.setRequestMethod("GET");
            return connection.getResponseCode() == 200;
        } catch (Exception e) {
            return false;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }
}
