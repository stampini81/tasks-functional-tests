package br.ce.wcaquino.tasks.functional;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.net.HttpURLConnection;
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
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class TasksTest {

    private static final String BASE_URL = System.getProperty("tasks.frontend.url", "http://localhost:8002/tasks");
    private static final DateTimeFormatter UI_DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private WebDriver driver;
    private WebDriverWait wait;

    @BeforeClass
    public static void validarAmbiente() {
        Assume.assumeTrue("A aplicacao tasks nao esta disponivel para os testes funcionais.", paginaDisponivel(BASE_URL));
    }

    @Before
    public void setup() {
        driver = acessarAplicacao();
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
    }

    public WebDriver acessarAplicacao() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        WebDriver webDriver = new ChromeDriver(options);
        webDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        webDriver.navigate().to(BASE_URL);
        return webDriver;
    }

    @After
    public void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    public void deveExibirElementosPrincipaisDaHome() {
        assertEquals("Tasks", driver.getTitle());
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
        driver.findElement(By.id("addTodo")).click();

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
        driver.findElement(By.id("addTodo")).click();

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
        driver.findElement(By.id("addTodo")).click();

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
        driver.findElement(By.id("addTodo")).click();

        preencherFormulario(taskName, formatarDataUi(LocalDate.now().plusDays(10)));
        clicarSalvar();

        assertEquals("Success!", texto(By.id("message")));

        WebElement linha = localizarLinhaDaTarefa(taskName);
        linha.findElement(By.linkText("Remove")).click();

        wait.until(ExpectedConditions.or(
            ExpectedConditions.stalenessOf(linha),
            ExpectedConditions.not(ExpectedConditions.textToBePresentInElementLocated(By.tagName("body"), taskName))
        ));

        if (elementoExiste(By.id("message"))) {
            assertEquals("Success!", texto(By.id("message")));
        }
        assertFalse(paginaContemTexto(taskName));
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
        wait.until(ExpectedConditions.or(
            ExpectedConditions.visibilityOfElementLocated(By.id("message")),
            ExpectedConditions.visibilityOfElementLocated(By.id("todoTable"))
        ));
    }

    private WebElement localizarLinhaDaTarefa(String taskName) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("todoTable")));
        for (WebElement linha : driver.findElements(By.cssSelector("#todoTable tbody tr"))) {
            if (linha.getText().contains(taskName)) {
                return linha;
            }
        }
        throw new AssertionError("Nao encontrou a tarefa criada: " + taskName);
    }

    private String texto(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by)).getText();
    }

    private String valor(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by)).getAttribute("value");
    }

    private boolean elementoExiste(By by) {
        try {
            return driver.findElement(by).isDisplayed();
        } catch (NoSuchElementException e) {
            return false;
        }
    }

    private boolean paginaContemTexto(String texto) {
        return driver.findElement(By.tagName("body")).getText().contains(texto);
    }

    private String formatarDataUi(LocalDate data) {
        return data.format(UI_DATE_FORMAT);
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
