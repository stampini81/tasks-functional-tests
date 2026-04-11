package br.ce.wcaquino.tasks.prod;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class HealthCheckTest {

    private static final String BASE_URL = System.getProperty("tasks.frontend.url", "http://host.docker.internal:8001/tasks/");
    private static final String GRID_URL = System.getProperty("selenium.grid.url", "http://localhost:4444");
    private static final String BROWSER = System.getProperty("selenium.browser", "chrome");
    private static final DateTimeFormatter UI_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private WebDriver driver;
    private WebDriverWait driverWait;

    @BeforeClass
    public static void validarAmbiente() {
        Assume.assumeTrue("A aplicacao tasks nao esta disponivel para o health check.", paginaDisponivel(BASE_URL));
    }

    @Before
    public void setup() {
        driver = criarDriverRemoto();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        driver.navigate().to(BASE_URL);
        driverWait = new WebDriverWait(driver, Duration.ofSeconds(10));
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

    @Test
    public void deveRemoverTarefaCriadaComSucessoEmProducao() {
        String taskName = "Remover prod " + System.currentTimeMillis();

        driver.findElement(By.id("addTodo")).click();
        preencherFormulario(taskName, formatarDataUi(LocalDate.now().plusDays(10)));
        clicarSalvar();

        assertEquals("Success!", texto(By.id("message")));

        WebElement linha = localizarLinhaDaTarefa(taskName);
        linha.findElement(By.cssSelector("a.btn.btn-outline-danger.btn-sm")).click();

        driverWait.until(ExpectedConditions.or(
            ExpectedConditions.stalenessOf(linha),
            ExpectedConditions.not(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"), taskName))
        ));

        assertEquals("Success!", texto(By.id("message")));
        assertTrue("A tarefa removida nao deveria mais aparecer na tela.", !paginaContemTexto(taskName));
    }

    private void preencherFormulario(String task, String dueDate) {
        WebElement taskInput = driver.findElement(By.id("task"));
        WebElement dueDateInput = driver.findElement(By.id("dueDate"));

        taskInput.clear();
        taskInput.sendKeys(task);
        dueDateInput.clear();
        dueDateInput.sendKeys(dueDate);
    }

    private void clicarSalvar() {
        driver.findElement(By.id("saveButton")).click();
        driverWait.until(ExpectedConditions.or(
            ExpectedConditions.visibilityOfElementLocated(By.id("message")),
            ExpectedConditions.visibilityOfElementLocated(By.id("todoTable"))
        ));
    }

    private WebElement localizarLinhaDaTarefa(String taskName) {
        driverWait.until(ExpectedConditions.visibilityOfElementLocated(By.id("todoTable")));
        for (WebElement linha : driver.findElements(By.cssSelector("#todoTable tbody tr"))) {
            if (linha.getText().contains(taskName)) {
                return linha;
            }
        }
        throw new AssertionError("Nao encontrou a tarefa criada em producao: " + taskName);
    }

    private String texto(By by) {
        return driverWait.until(ExpectedConditions.visibilityOfElementLocated(by)).getText();
    }

    private boolean paginaContemTexto(String texto) {
        return driver.findElement(By.tagName("body")).getText().contains(texto);
    }

    private String formatarDataUi(LocalDate data) {
        return data.format(UI_DATE_FORMAT);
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
