package br.ce.wcaquino.tasks.functional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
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

public class TasksTest {

    private static final String BASE_URL = System.getProperty("tasks.frontend.url", "http://host.docker.internal:8001/tasks/");
    private static final String GRID_URL = System.getProperty("selenium.grid.url", "http://localhost:4444");
    private static final String BROWSER = System.getProperty("selenium.browser", "chrome");
    private static final DateTimeFormatter UI_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ThreadLocal<WebDriver> driver = new ThreadLocal<WebDriver>();
    private final ThreadLocal<WebDriverWait> driverWait = new ThreadLocal<WebDriverWait>();

    @BeforeClass
    public static void validarAmbiente() {
        Assume.assumeTrue("A aplicacao tasks nao esta disponivel para os testes funcionais.", paginaDisponivel(BASE_URL));
    }

    @Before
    public void setup() {
        WebDriver webDriver = acessarAplicacao();
        driver.set(webDriver);
        driverWait.set(new WebDriverWait(webDriver, Duration.ofSeconds(10)));
    }

    public WebDriver acessarAplicacao() {
        WebDriver webDriver = criarDriverRemoto();
        webDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        webDriver.navigate().to(BASE_URL);
        return webDriver;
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

    @After
    public void tearDown() {
        WebDriver webDriver = driver.get();
        if (webDriver != null) {
            webDriver.quit();
        }
        driver.remove();
        driverWait.remove();
    }

    @Test
    public void deveExibirElementosPrincipaisDaHome() {
        assertEquals("Tasks", driver().getTitle());
        assertEquals("Tasks", texto(By.tagName("h1")));
        assertEquals("A very simple task management tool", texto(By.cssSelector("p.lead")));
        assertTrue(elementoExiste(By.id("addTodo")));
        assertEquals("Add Todo", texto(By.id("addTodo")));

        if (elementoExiste(By.id("todoTable"))) {
            assertEquals("Task", texto(By.cssSelector("#todoTable thead th:nth-child(1)")));
            assertEquals("Due Date", texto(By.cssSelector("#todoTable thead th:nth-child(2)")));
            assertEquals("Action", texto(By.cssSelector("#todoTable thead th:nth-child(3)")));
        }
    }

    @Test
    public void deveAbrirTelaDeCadastroComTodosOsCampos() {
        // clicar em Add Todo
        driver().findElement(By.id("addTodo")).click();

        assertEquals("Tasks", texto(By.tagName("h1")));
        assertTrue(elementoExiste(By.id("task")));
        assertTrue(elementoExiste(By.id("dueDate")));
        assertTrue(elementoExiste(By.id("saveButton")));
        assertEquals("Save", valor(By.id("saveButton")));
    }

    @Test
    public void deveSalvarTarefaComSucesso() {
        String taskName = "Teste funcional " + System.currentTimeMillis();

        // clicar em Add Todo
        driver().findElement(By.id("addTodo")).click();

        // escrever descricao
        preencherFormulario(taskName, formatarDataUi(LocalDate.now().plusDays(7)));

        // clicar em salvar
        clicarSalvar();

        // validar mensagem de sucesso
        assertEquals("Success!", texto(By.id("message")));
        assertTrue(paginaContemTexto(taskName));
    }

    @Test
    public void naoDeveSalvarTarefaComDataPassada() {
        // clicar em Add Todo
        driver().findElement(By.id("addTodo")).click();

        preencherFormulario("Tarefa invalida", formatarDataUi(LocalDate.now().minusDays(1)));

        clicarSalvar();

        assertEquals("Due date must not be in past", texto(By.id("message")));
        assertTrue(elementoExiste(By.id("task")));
        assertTrue(elementoExiste(By.id("dueDate")));
    }

    @Test
    public void deveRemoverTarefaCriadaComSucesso() {
        String taskName = "Remover funcional " + System.currentTimeMillis();

        // clicar em Add Todo
        driver().findElement(By.id("addTodo")).click();

        preencherFormulario(taskName, formatarDataUi(LocalDate.now().plusDays(10)));
        clicarSalvar();

        assertEquals("Success!", texto(By.id("message")));

        WebElement linha = localizarLinhaDaTarefa(taskName);
        linha.findElement(By.linkText("Remove")).click();

        driverWait().until(ExpectedConditions.or(
            ExpectedConditions.stalenessOf(linha),
            ExpectedConditions.not(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"), taskName))
        ));

        if (elementoExiste(By.id("message"))) {
            assertEquals("Success!", texto(By.id("message")));
        }
        assertFalse(paginaContemTexto(taskName));
    }

    private void preencherFormulario(String task, String dueDate) {
        WebElement taskInput = driver().findElement(By.id("task"));
        WebElement dueDateInput = driver().findElement(By.id("dueDate"));

        taskInput.clear();
        taskInput.sendKeys(task);
        dueDateInput.clear();
        dueDateInput.sendKeys(dueDate);
    }

    private void clicarSalvar() {
        driver().findElement(By.id("saveButton")).click();
        driverWait().until(ExpectedConditions.or(
            ExpectedConditions.visibilityOfElementLocated(By.id("message")),
            ExpectedConditions.visibilityOfElementLocated(By.id("todoTable"))
        ));
    }

    private WebElement localizarLinhaDaTarefa(String taskName) {
        driverWait().until(ExpectedConditions.visibilityOfElementLocated(By.id("todoTable")));
        for (WebElement linha : driver().findElements(By.cssSelector("#todoTable tbody tr"))) {
            if (linha.getText().contains(taskName)) {
                return linha;
            }
        }
        throw new AssertionError("Nao encontrou a tarefa criada: " + taskName);
    }

    private String texto(By by) {
        return driverWait().until(ExpectedConditions.visibilityOfElementLocated(by)).getText();
    }

    private String valor(By by) {
        return driverWait().until(ExpectedConditions.visibilityOfElementLocated(by)).getAttribute("value");
    }

    private boolean elementoExiste(By by) {
        try {
            return driver().findElement(by).isDisplayed();
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private boolean paginaContemTexto(String texto) {
        return driver().findElement(By.tagName("body")).getText().contains(texto);
    }

    private String formatarDataUi(LocalDate data) {
        return data.format(UI_DATE_FORMAT);
    }

    private WebDriver driver() {
        return driver.get();
    }

    private WebDriverWait driverWait() {
        return driverWait.get();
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
