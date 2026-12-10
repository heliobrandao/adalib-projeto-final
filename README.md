# AdaLib — Projeto Final: Testes Automatizados

Aplicação de gestão de biblioteca e empréstimos em **Java 17 + Spring Boot 3.4**, utilizada no projeto final de testes automatizados. A suíte cobre testes unitários, Mockito, TDD, fatia web, integração com H2 e interface web com Selenium.

## 1. Integrantes e divisão de frentes

| Integrante | Responsabilidade |
| :--- | :--- |
| Henrique | Testes unitários com JUnit 5, AAA, F.I.R.S.T., exceções e parametrização. |
| Karla | Testes de serviços com Mockito e integração com Spring Boot + H2. |
| Edgar | Testes de Controller com `@WebMvcTest`, MockMvc, JSON e tratamento de erros. |
| Hélio | TDD da `CalculadoraMultaAtrasoService`, JaCoCo, extras e apresentação. |
| Todos | Testes da interface com Selenium e Page Object Model. |

## 2. Como executar

Aplicação:

```bash
mvn spring-boot:run
```

Portal: `http://localhost:8080/biblioteca.html`

Suíte completa e Quality Gate:

```bash
mvn clean test jacoco:check
```

Relatório de cobertura: `target/site/jacoco/index.html`.

### Resultado validado em 10/12/2026

- **80 testes executados**, 0 falhas, 0 erros e 0 ignorados.
- **`BUILD SUCCESS`** no comando completo.
- **JaCoCo: `All coverage checks have been met`**, atendendo ao mínimo global configurado de 80% para linhas e branches.
- **Calculadora de multas:** 100% de cobertura de linhas e branches, conforme relatório verificado anteriormente.
- Os percentuais globais exatos da execução de 80 testes não foram informados no log; consulte o relatório HTML para registrá-los.

## 3. Mapa da Pirâmide de Testes e Decisões de Qualidade

| Camada | Classes | O que valida? | Por que nesta camada? |
| :--- | :--- | :--- | :--- |
| **Unitário (JUnit 5)** | `LivroTest`, `EmprestimoTest` | Controle de cópias, valores negativos e finalização de devolução. | Regras de domínio isoladas, sem banco ou Spring. |
| **Unitário (Mockito)** | `LivroServiceTest`, `EmprestimoServiceTest` | Cadastro, empréstimos, devoluções, limites e interações com dependências simuladas. | Isola regras e verifica chamadas com `verify`, `never` e `ArgumentCaptor`. |
| **TDD (JUnit 5)** | `CalculadoraMultaAtrasoServiceTest` | Carência, tarifas, desconto, teto, validações e arredondamento. | Evolução incremental Red → Green → Refactor, com testes rápidos. |
| **Fatia Web (`@WebMvcTest`)** | `LivroControllerTest`, `EmprestimoControllerTest` | Status HTTP `200`, `201` + `Location`, `400`, `404`, `422`, JSON e erros padronizados. | Testa contrato HTTP com `MockMvc` e `@MockitoBean`, sem banco. |
| **Integração (Spring Boot + H2)** | `BibliotecaIntegrationTest` | Fluxos de cadastro, empréstimo e devolução, resposta HTTP e estado persistido. | Exercita Controller → Service → JPA → H2 em conjunto. |
| **Interface Web (Selenium + POM)** | `BibliotecaPage`, `BibliotecaSeleniumTest` | Abertura do portal, catálogo, cadastro com sucesso, erro por título vazio e simulação de multa com desconto. | Valida HTML, seletores, interações reais no navegador e atualização assíncrona com `WebDriverWait`. |
| **Arquitetura (ArchUnit, extra)** | `ArquiteturaTest` | Impede dependência direta de Controllers em Repositories e exige que classes `@Service` estejam no pacote `service`. | Detecta violações estruturais automaticamente, sem subir a aplicação. |
| **Cobertura (JaCoCo)** | `pom.xml` | Cobertura global de linhas e branches e cobertura específica da calculadora. | Quality Gate automatizado evita regressões de cobertura. |

### Execução Selenium no ambiente corporativo

Foram executados **4 testes Selenium**, sem falhas, com **Microsoft Edge em modo `--headless=new`** e EdgeDriver local compatível. O Page Object usa `By.id`, `By.cssSelector`, `Select`, `WebDriverWait` (sem `Thread.sleep`) e encerra o driver com `driver.quit()` no `@AfterEach`.

 Na estação corporativa, a execução automática do Selenium Manager foi bloqueada por política de grupo; por isso foi usado EdgeDriver na validação local. O caminho local do EdgeDriver não é portátil para outras máquinas.

## 4. Relatório de bugs encontrados e corrigidos

| # | Classe / método | Problema | Evidência por teste | Correção |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `Livro.decrementarCopia()` | Permitia diminuir cópias mesmo com estoque zero. | `testDecrementarSemCopias()` | `IllegalStateException` quando não há cópias disponíveis. |
| 2 | Construtor de `Livro` | Aceitava quantidade inicial negativa. | `testCriarLivroComQuantidadeNegativa()` | `IllegalArgumentException` para cópias menores que zero. |
| 3 | `LivroService` / validação de livro | Validação de cópias negativas também precisava ser considerada no fluxo de cadastro. | Cenários de validação de cadastro; teste redundante de cópias negativas no serviço foi removido após validação no construtor. | Regras de entrada alinhadas à entidade e testes do serviço ajustados. |
| 4 | `EmprestimoService.realizarEmprestimo()` | Permitia empréstimo quando o leitor já tinha três ativos. | `naoDeveEmprestarQuandoLimiteAtivoFoiAtingido()` | Comparação do total ativo com `>= LIMITE_EMPRESTIMOS_ATIVOS`. |
| 5 | `EmprestimoService.registrarDevolucao()` | Não restaurava a cópia ao devolver. | `deveRegistrarDevolucaoERestaurarCopia()` | Chamada a `incrementarCopia()` na devolução. |
| 6 | `CriarEmprestimoRequest.diasPrazo` | Prazo omitido era tratado como zero em vez de usar o padrão de um dia. | `BibliotecaIntegrationTest.deveUsarPrazoPadraoQuandoDiasPrazoForOmitido` | Campo `Integer`, com `null` convertido em `1`; zero explícito continua inválido. |

### Desenvolvimento com TDD

A `CalculadoraMultaAtrasoService` foi construída em ciclos **Red → Green → Refactor** para validar: entradas inválidas, carência de até dois dias, tarifas `COMUM`/`TECNICO`/`RARO`, desconto de estudante (exceto livros raros), teto pelo valor de reposição e arredondamento para duas casas decimais. A classe atingiu **100% de linhas e branches** no JaCoCo.

## 5. Extras implementados (escopo aberto)

### Extra 1: Testes de arquitetura com ArchUnit — concluído

Foi adicionada a dependência `com.tngtech.archunit:archunit-junit5` (escopo `test`) e criada a classe `src/test/java/com/ada/biblioteca/architecture/ArquiteturaTest.java`.

As regras automatizadas são:

1. **Controllers não podem depender diretamente de Repositories**, preservando a separação Controller → Service → Repository.
2. **Classes anotadas com `@Service` devem estar no pacote `service`**.

Executar apenas os testes de arquitetura:

```bash
mvn clean test "-Dtest=ArquiteturaTest"
```

**Evidência:** em 10/12/2026, as duas regras passaram (`Tests run: 2, Failures: 0, Errors: 0`). Na validação conjunta, `mvn clean test jacoco:check` executou **80 testes**, sem falhas, com **Quality Gate aprovado** e `BUILD SUCCESS`.

