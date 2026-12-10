package com.ada.biblioteca.ui;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;

import java.time.Duration;

public class BibliotecaPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public BibliotecaPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(
                driver,
                Duration.ofSeconds(5)
        );
    }

    public void abrir(String url) {
        driver.get(url);
    }

    public String obterTitulo() {
        return driver.findElement(
                By.cssSelector("h1")
        ).getText();
    }

    public boolean catalogoEstaVisivel() {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.id("tabela-acervo")
                )
        ).isDisplayed();
    }

    public void cadastrarLivro(
        String isbn,
        String titulo,
        String autor,
        String categoria
    ) {

        // Preenche os campos
        driver.findElement(By.id("isbn-livro"))
                .sendKeys(isbn);

        driver.findElement(By.id("titulo-livro"))
                .sendKeys(titulo);

        driver.findElement(By.id("autor-livro"))
                .sendKeys(autor);

        // Seleciona a categoria
        Select selectCategoria = new Select(
                driver.findElement(By.id("categoria-livro"))
        );

        selectCategoria.selectByValue(categoria);

        // Aciona o cadastro
        driver.findElement(By.id("btn-cadastrar-livro"))
                .click();
    }

    public String aguardarMensagemCadastro() {

        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("#alerta-acervo.sucesso")
                )
        ).getText();
    }

    public String aguardarMensagemErroCadastro() {
        return wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                        By.cssSelector("#alerta-acervo.erro")
                )
        ).getText();
    }

    public void simularMulta(
        int diasAtraso,
        String categoria,
        double valorReposicao,
        boolean estudante
    ) {

        // Preenche os dias de atraso
        var campoDias = driver.findElement(
                By.id("simulador-dias")
        );

        campoDias.clear();
        campoDias.sendKeys(String.valueOf(diasAtraso));

        // Seleciona a categoria
        Select selectCategoria = new Select(
                driver.findElement(By.id("simulador-categoria"))
        );

        selectCategoria.selectByValue(categoria);

        // Preenche o valor de reposição
        var campoValor = driver.findElement(
                By.id("simulador-valor-livro")
        );

        campoValor.clear();
        campoValor.sendKeys(
                String.valueOf(valorReposicao)
        );

        // Marca ou desmarca o estudante
        var checkbox = driver.findElement(
                By.id("simulador-estudante")
        );

        if (checkbox.isSelected() != estudante) {
            checkbox.click();
        }

        // Executa a simulação
        driver.findElement(
                By.id("btn-simular-multa")
        ).click();
    }

    public String aguardarResultadoMulta() {

    wait.until(
            ExpectedConditions.visibilityOfElementLocated(
                    By.id("resultado-multa")
            )
        );

        return driver.findElement(
                By.id("valor-multa-calculado")
        ).getText();
    }
}