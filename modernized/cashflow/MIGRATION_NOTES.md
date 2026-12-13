# MIGRATION_NOTES — mifos cashflow → Spring Boot 4.2.0 + Java 21

驗證結果：在 `modernized/cashflow/` 執行 `mvn -B -o -fae test`，131 個測試執行（68 個 TC；參數化 TC 每個子案例各算一次），失敗 0、錯誤 0、跳過 0，BUILD SUCCESS。沒有任何 `@Disabled`、assume 或條件略過。

套件根 `org.mifos.cashflow`。測試類別縮寫：BA＝`web.BoundaryApiTest`、MG＝`web.MonthGenerationApiTest`、MC＝`web.MaxMonthsConfigApiTest`、VA＝`web.ValidationApiTest`、CA＝`web.CalculationApiTest`、SA＝`web.SaveApiTest`、SL＝`web.SaveLegacyDdlApiTest`、RC＝`web.RequestContractApiTest`、MB＝`config.MessageBundleTest`。

## 1. TC 對照（TC-CF → 測試方法）

| TC | 測試類別#方法 | 結果 |
|---|---|---|
| 001 | BA#sameDates | 綠 |
| 002 | BA#extremeDays | 綠 |
| 003 | BA#spanYears | 綠 |
| 004 | BA#spanYearsExtreme | 綠 |
| 005 | BA#daysInMiddle | 綠 |
| 006 | BA#lastBeforeFirst（參數化 a、b） | 綠 |
| 007 | BA#monthEndSame | 綠 |
| 008 | MG#generate | 綠 |
| 009 | MG#countByNumber（參數化 a–d） | 綠 |
| 010 | MG#startMonthOutOfRange（參數化 a、b） | 綠 |
| 011 | MG#maxMonthsDefault（參數化 a–f） | 綠 |
| 012 | MC#maxMonthsConfigurable（參數化 a–c） | 綠 |
| 013 | VA#notesBoundaryOk（參數化 a–c） | 綠 |
| 014 | VA#notes301 | 綠 |
| 015 | VA#notesSurrogate（參數化 a、b） | 綠 |
| 016 | VA#missingExpenseRevenue（參數化 a–c） | 綠 |
| 017 | VA#zeroNegative | 綠 |
| 018 | VA#capitalLiabilityOk | 綠 |
| 019 | VA#flagFalseSkips | 綠 |
| 020 | VA#capitalZero | 綠 |
| 021 | VA#bothNull | 綠 |
| 022 | VA#bothNegative | 綠 |
| 023 | VA#indebtedGe | 綠 |
| 024 | VA#indebtedUnterminated | 綠 |
| 025 | VA#indebtedLess | 綠 |
| 026 | VA#indebtedConditions（參數化 a–f） | 綠 |
| 027 | VA#indebtedEqualBoundary（參數化 a、b） | 綠 |
| 028 | VA#indebtedHalfEven | 綠 |
| 029 | VA#liabilityZeroOk | 綠 |
| 030 | VA#capitalZeroNoDivide | 綠 |
| 031 | VA#cumulativeNegative | 綠 |
| 032 | VA#skipCumulativeOnError | 綠 |
| 033 | VA#totalsComputed | 綠 |
| 034 | VA#cumulativeZeroBoundary（參數化 a、b） | 綠 |
| 035 | VA#cumulativeUnordered | 綠 |
| 036 | VA#emptyMonthsTotals | 綠 |
| 037 | VA#cumulativeExcludesLoan | 綠 |
| 038 | CA#repaymentCapacity | 綠 |
| 039 | CA#repaymentHalfUp | 綠 |
| 040 | CA#repaymentInvalid（參數化 a–c） | 綠 |
| 041 | CA#totalBalance（a、b 兩次請求在同一方法） | 綠 |
| 042 | CA#disbursementMonth | 綠 |
| 043 | CA#disbursementCrossMonth（參數化 a、b） | 綠 |
| 044 | CA#loanDecimal | 綠 |
| 045 | CA#disbursementNulls（參數化 a、b） | 綠 |
| 046 | CA#loanNull（a、b 兩次請求在同一方法） | 綠 |
| 047 | CA#transform | 綠 |
| 048 | CA#transformNulls（參數化 a、b） | 綠 |
| 049 | SA#saveBasic | 綠 |
| 050 | SA#saveTotals | 綠 |
| 051 | SA#saveNoMonths（參數化 a–c） | 綠 |
| 052 | SA#saveNoValidation | 綠 |
| 053 | SA#saveBadElement（參數化 a、b） | 綠 |
| 054 | SA#tableStructure | 綠 |
| 055 | MG#prepareForm（參數化 a、b） | 綠 |
| 056 | CA#orderKept | 綠 |
| 057 | MG#retrieveForm（參數化 a、b） | 綠 |
| 058 | CA#noDetailTotals（參數化 a–c） | 綠 |
| 059 | VA#noDetailOrEmpty（a、b 兩次請求在同一方法） | 綠 |
| 060 | RC#structuralFields（參數化 23 個子案例） | 綠 |
| 061 | CA#monthsAbsent（參數化 a–c） | 綠 |
| 062 | VA#errorOrder | 綠 |
| 063 | VA#cumulativeThenCapital | 綠 |
| 064 | VA#codeArgsUnderZhTw | 綠 |
| 065 | MB#keysCopied | 綠 |
| 066 | VA#absentKeys（參數化 a–d） | 綠 |
| 067 | RC#amountWrongType | 綠 |
| 068 | SL#saveOnHandWrittenDdl | 綠 |

## 2. 偏離設計之處與理由

1. **多出 1 個測試輔助類別 `web.TestJson`**（C3 沒列）。放 JSON 組裝（`m(...)`、`form(...)`）與共用斷言（`expect400`、`expect422`、`dec`），避免在 8 個測試類別重複。它不含任何 `@Test`。
2. **`schema.sql` 放在 `src/main/resources/`，不在 `src/test/resources/`**（C3 寫在 test）。依 stage 5 核准附註 7：main 的預設設定必須是 `ddl-auto=none` 加 `schema.sql`，啟動時不得重建表。`ddl-auto=create` 只出現在 `src/test/resources/application.properties`。
   - 該測試檔會遮蔽 main 的 `application.properties`，所以 `cashflow.max-months`、`spring.messages.*` 在兩邊各寫一份，內容相同。
   - `legacy-ddl` profile（`src/test/resources/application-legacy-ddl.properties`）用 main 的 `schema.sql`。
   - `.gitignore` 仍有 `!*.sql`；`git status --short --ignored` 只有 `target/` 被忽略，`schema.sql` 沒被排除。
3. **依賴只用白名單 7 個**，C2 沒有衝突。沒有加 `spring-boot-maven-plugin`（不必要）。
4. **Boot 4 名稱核對**：
   - `spring-boot-starter-webmvc`、`@AutoConfigureMockMvc`（`org.springframework.boot.webmvc.test.autoconfigure`）、`@SpringBootTest` 都能編譯並執行。
   - `HandlerMethodValidationException` 存在。
   - 缺 body 與 JSON 錯誤都丟 `HttpMessageNotReadableException`（TC-060 子案例 20–23 通過）。
   - `List<@NotNull @Valid MonthDto>` 的元素驗證會觸發（子案例 10、11、13–16 通過），所以 service 入口的備援檢查只留在 `CashFlowService.save`。
   - `spring.messages.fallback-to-system-locale=false` 屬性有效（TC-064 通過）。
   - 沒有用到的切片註解（`@DataJpaTest`、`@WebMvcTest`、`TestEntityManager`、`AutoConfigureTestDatabase`、`@MockitoBean`）：全部用 `@SpringBootTest`，沒有驗證這些名稱。
   - 沒有用到 `ObjectMapper`，測試直接用 JSON 字串。
5. **`@Valid` 只標在型別參數上**（`List<@NotNull @Valid MonthDto>`），不標在容器上，避免 Hibernate Validator 的 HV000271 棄用警告。
6. **`ApiExceptionHandler` 另有兜底 `Exception` 處理**（核准附註 8）。實作 `ErrorResponse` 的例外（404、405、415 等）維持 Spring 原狀態碼與 body；其他未預期例外回 500，body 為 errors 格式，code 為 `cashFlow.internal.error`（新增代碼）。
7. **`numberOfMonths` 用 `BigDecimal`**，`startYear`／`startMonth`／`noOfMonths` 用 `Integer`（核准附註 3）。上限檢查在展開前先算筆數（`ceil` 後與 `cashflow.max-months` 比），不先展開再數（核准附註 4）。
8. **loanAmount 與舊系統 `Double` 簽名的已知差異**：E7 的 `loanAmount` 以 `BigDecimal` 接收，再以 `BigDecimal.valueOf(loanAmount.doubleValue())` 轉換，對應舊 `BigDecimal.valueOf(loanAmount)`（`cashflow/src/main/java/org/mifos/platform/cashflow/ui/controller/CashFlowController.java:83-100`）。超過雙精度可表示的小數位時，與舊系統可能有差異；一般的小數（如 1000.10 → 1000.1，TC-044）結果相同。
9. **E7、E8 的 `monthlyCashFlows` 元素不含 `cumulativeCashFlow` 的型別拆分**：E2、E3、E4 用 `MonthDto`（4 欄），E7、E8 用 `CumulativeMonthDto`（5 欄），所以 E2～E4 回應真的沒有該欄位，不是 null。
10. **E8 內部實作**：沿用 `CashFlowFormModel.normalized()` 套 BR3.1。`CashFlowFormModel.normalized()` 與 `LoanAccountCashFlow` 的對應沒有獨立類別，E8 回應直接用 `LoanCashFlowResponse`。
11. **訊息檔已照抄**（OQ3 解除）：`src/main/resources/cashflow_messages.properties` 是舊 `cashflow/src/main/resources/org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties` 的逐字複本（含 `cashflow.*` 與 `cashflow.summary.*` 等非錯誤碼 key，原樣保留，未刪）。
    - 9 個錯誤碼 key 的大小寫已逐字核對（TC-065）。
    - 與需求文件的差異：舊 properties 的 `indebtednessRatio` 訊息是 `Indebtedness rate of the client is {0} % which is greater than allowed value of {1} %.`，與程式內 defaultText `Indebtedness rate of the client is {0} which should be lesser than the allowable value of {1}`（`cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:94-96`）完全不同。
    - 舊 `CashFlowValidator.java:126-151` 的 expense、revenue、notes defaultText 原文與 properties 相同（都有句點）。
    - 其餘 defaultText 與 properties 只差句尾句點：`CashFlowValidator.java:104-120` 的 capital、liability（含 `Please specify the total capital`、`Total Liability needs to be non negative` 等）及 cumulative（`CashFlowValidator.java:57-64`）都沒有句點，properties 有。新程式的 defaultText 照舊原文（無句點）。
    - 新程式一律以 properties 為準，defaultText 只在查不到 code 時使用。
12. **TC-064 多斷言了 `message` 全文**：`Please specify expense for May 2012.`（C9 只要求非空）。這是在 C9 之上加強，沒有改期望值。
13. **數字 args 格式（OQ2）**：依假設用 `String.valueOf(double)`，如 `"1005.0"`、`"3045.45"`。測試照 C9 逐字斷言。≥ 10^7 的值會變成科學記號，這與假設一致，沒有特別處理。
14. **E7 確認 BR-CF-014 推論**：舊 `retrieveMonthlyCashflowDetails`（`cashflow/src/main/java/org/mifos/platform/cashflow/ui/controller/CashFlowController.java:91-109`）呼叫 `MonthlyCashFlowForm.getCumulativeCashFlow()`（`cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/MonthlyCashFlowForm.java:66-67`），它走 `MonthlyCashFlowDetail.getCumulativeCashFlow()`（`serviceInterfaces/src/main/java/org/mifos/platform/cashflow/service/MonthlyCashFlowDetail.java:71-72`）再到 `CashFlowDetail.getCumulativeCashFlowForMonth`（`serviceInterfaces/src/main/java/org/mifos/platform/cashflow/service/CashFlowDetail.java:53-61`）對 `revenue`、`expense` 做 `subtract`，任一為 null 會 NPE。推論成立，E7 保留在 C3。
15. **使用 Jackson 3 預設行為**：未對 `LocalDate` 加 `@JsonFormat`，預設就輸出 `yyyy-MM-dd`；`"2009-02-30"` 這類非法日期被拒絕（TC-060 子案例 2）。
16. **測試隔離**：SA、SL 的 `@BeforeEach` 呼叫 `repository.deleteAll()`；其餘 API 測試不碰資料庫。

## 3. 可能有誤的 TC

目前沒有發現與舊原始碼矛盾的 TC：68 個 TC 的期望值都照 C9 原樣保留，實作後全綠。以下僅列出「期望值屬推論、已用舊程式算式交叉核對」的項目，供人工複核，不是矛盾：

| TC | 算式 | 依據 |
|---|---|---|
| TC-CF-028 | (0.01+10)×100÷8 = 125.125 → HALF_EVEN 125.12 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:92-93`（`divide(totalCapital,2,RoundingMode.HALF_EVEN)`） |
| TC-CF-039 | 1001÷8 = 125.125 → HALF_UP 125.13 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:138-141` |
| TC-CF-033 | 支出 20+25+31=76、收入 90；累計 10、15、14 皆 > 0 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:66-76`（取代舊測試 #21 的 76／55） |

另有一處與 C9 文字相關的觀察：TC-CF-026 的 d（`monthlyCashFlows` 缺席）依 BR3.1 把資本視為 0，所以得到 `[CAP0]`，與 C9 期望一致；舊程式 `CashFlowValidator.java:85-99` 的負債比判斷不會在資本為 0 時執行，兩者吻合。

## 4. 唯讀衝突的處理

沒有任何上游要求需要修改唯讀檔案（根 `pom.xml`、`cashflow/**`、各模組 `src/test/**`）。所有新增檔案都在 `modernized/cashflow/` 底下；舊程式碼只讀取，不修改、不刪除、不改名。新專案是獨立 Maven 專案，不掛到根 `pom.xml` 的 `<modules>`，也不依賴任何 `org.mifos` 模組。
