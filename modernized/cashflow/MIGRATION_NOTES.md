# MIGRATION_NOTES

驗證指令：`mvn -B -o -fae test`（在 `modernized/cashflow/`）。結果：113 個測試（68 個 TC，參數化方法展開後為 113 次執行），失敗 0、錯誤 0、跳過 0。

## 1. TC 對照

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001 | BoundaryApiTest#sameDates | 綠 |
| TC-CF-002 | BoundaryApiTest#extremeDays | 綠 |
| TC-CF-003 | BoundaryApiTest#spanYears | 綠 |
| TC-CF-004 | BoundaryApiTest#spanYearsExtreme | 綠 |
| TC-CF-005 | BoundaryApiTest#daysInMiddle | 綠 |
| TC-CF-006 | BoundaryApiTest#lastBeforeFirst | 綠 |
| TC-CF-007 | BoundaryApiTest#monthEndSame | 綠 |
| TC-CF-008 | MonthGenerationApiTest#generate | 綠 |
| TC-CF-009 | MonthGenerationApiTest#countByNumber | 綠 |
| TC-CF-010 | MonthGenerationApiTest#startMonthOutOfRange | 綠 |
| TC-CF-011 | MonthGenerationApiTest#maxMonthsDefault | 綠 |
| TC-CF-012 | MaxMonthsConfigApiTest#maxMonthsConfigurable | 綠 |
| TC-CF-013 | ValidationApiTest#notesBoundaryOk | 綠 |
| TC-CF-014 | ValidationApiTest#notes301 | 綠 |
| TC-CF-015 | ValidationApiTest#notesSurrogate | 綠 |
| TC-CF-016 | ValidationApiTest#missingExpenseRevenue | 綠 |
| TC-CF-017 | ValidationApiTest#zeroNegative | 綠 |
| TC-CF-018 | ValidationApiTest#capitalLiabilityOk | 綠 |
| TC-CF-019 | ValidationApiTest#flagFalseSkips | 綠 |
| TC-CF-020 | ValidationApiTest#capitalZero | 綠 |
| TC-CF-021 | ValidationApiTest#bothNull | 綠 |
| TC-CF-022 | ValidationApiTest#bothNegative | 綠 |
| TC-CF-023 | ValidationApiTest#indebtedGe | 綠 |
| TC-CF-024 | ValidationApiTest#indebtedUnterminated | 綠 |
| TC-CF-025 | ValidationApiTest#indebtedLess | 綠 |
| TC-CF-026 | ValidationApiTest#indebtedConditions | 綠 |
| TC-CF-027 | ValidationApiTest#indebtedEqualBoundary | 綠 |
| TC-CF-028 | ValidationApiTest#indebtedHalfEven | 綠 |
| TC-CF-029 | ValidationApiTest#liabilityZeroOk | 綠 |
| TC-CF-030 | ValidationApiTest#capitalZeroNoDivide | 綠 |
| TC-CF-031 | ValidationApiTest#cumulativeNegative | 綠 |
| TC-CF-032 | ValidationApiTest#skipCumulativeOnError | 綠 |
| TC-CF-033 | ValidationApiTest#totalsComputed | 綠 |
| TC-CF-034 | ValidationApiTest#cumulativeZeroBoundary | 綠 |
| TC-CF-035 | ValidationApiTest#cumulativeUnordered | 綠 |
| TC-CF-036 | ValidationApiTest#emptyMonthsTotals | 綠 |
| TC-CF-037 | ValidationApiTest#cumulativeExcludesLoan | 綠 |
| TC-CF-038 | CalculationApiTest#repaymentCapacity | 綠 |
| TC-CF-039 | CalculationApiTest#repaymentHalfUp | 綠 |
| TC-CF-040 | CalculationApiTest#repaymentInvalid | 綠 |
| TC-CF-041 | CalculationApiTest#totalBalance | 綠 |
| TC-CF-042 | CalculationApiTest#disbursementMonth | 綠 |
| TC-CF-043 | CalculationApiTest#disbursementCrossMonth | 綠 |
| TC-CF-044 | CalculationApiTest#loanDecimal | 綠 |
| TC-CF-045 | CalculationApiTest#disbursementNulls | 綠 |
| TC-CF-046 | CalculationApiTest#loanNull | 綠 |
| TC-CF-047 | CalculationApiTest#transform | 綠 |
| TC-CF-048 | CalculationApiTest#transformNulls | 綠 |
| TC-CF-049 | SaveApiTest#saveBasic | 綠 |
| TC-CF-050 | SaveApiTest#saveTotals | 綠 |
| TC-CF-051 | SaveApiTest#saveNoMonths | 綠 |
| TC-CF-052 | SaveApiTest#saveNoValidation | 綠 |
| TC-CF-053 | SaveApiTest#saveBadElement | 綠 |
| TC-CF-054 | SaveApiTest#tableStructure | 綠 |
| TC-CF-055 | MonthGenerationApiTest#prepareForm | 綠 |
| TC-CF-056 | CalculationApiTest#orderKept | 綠 |
| TC-CF-057 | MonthGenerationApiTest#retrieveForm | 綠 |
| TC-CF-058 | CalculationApiTest#noDetailTotals | 綠 |
| TC-CF-059 | ValidationApiTest#noDetailOrEmpty | 綠 |
| TC-CF-060 | RequestContractApiTest#structuralFields | 綠 |
| TC-CF-061 | CalculationApiTest#monthsAbsent | 綠 |
| TC-CF-062 | ValidationApiTest#errorOrder | 綠 |
| TC-CF-063 | ValidationApiTest#cumulativeThenCapital | 綠 |
| TC-CF-064 | ValidationApiTest#codeArgsUnderZhTw | 綠 |
| TC-CF-065 | MessageBundleTest#keysCopied | 綠 |
| TC-CF-066 | ValidationApiTest#absentKeys | 綠 |
| TC-CF-067 | RequestContractApiTest#amountWrongType | 綠 |
| TC-CF-068 | SaveLegacyDdlApiTest#saveOnHandWrittenDdl | 綠 |

測試類別皆在 `org.mifos.cashflow.web`，`MessageBundleTest` 在 `org.mifos.cashflow.config`。一個 TC 恰好一個方法，參數化 TC 的子案例各自報告。

## 2. 偏離設計之處與理由

1. **多一個測試輔助類別 `web.ApiTestSupport`**（C3 白名單沒有）。理由：BA/MG/MC/VA/CA/SA/SL/RC 共用 JSON 組裝與 400／422 斷言輔助，避免重複。它沒有任何 `@Test`。
2. **`schema.sql` 放在 `src/main/resources/`，不放 `src/test/resources/`**（C3 寫在 test）。理由：核准附註 7 要求預設設定（`src/main`）為 `ddl-auto=none` 加 `schema.sql`。`legacy-ddl` profile 的測試（TC-CF-068）直接用它。`.gitignore` 仍含 `!*.sql`。
3. **`src/test/resources/application.properties`** 設 `ddl-auto=create`、`sql.init.mode=never`，並重複 `spring.messages.*`。理由：它會整份遮蔽 main 的同名檔，所以須重複（C4：預設與所有測試由實體產生結構）。`src/main` 的預設設定不會在啟動時重建表（核准附註 7）。
4. **未加兜底的 500 handler**（核准附註 8 提到）。理由：C6 只列四類例外對應 400；沒有全域 `Exception` handler，404／405／415 保持 Spring 原狀。
5. **E7 的 `loanAmount`** 以 `BigDecimal.valueOf(loanAmount.doubleValue())` 轉換（C 的決定與 TC-CF-044）。請求型別是 BigDecimal（附註 5）；與舊 `Double` 簽名在超過雙精度的小數位可能有差異，列為已知差異。
6. **`numberOfMonths` 的上限檢查在展開前**：先 `ceil` 成 BigDecimal 再與 `cashflow.max-months` 比，不先展開再數（核准附註 4）。
7. **`startYear`／`startMonth`／`noOfMonths` 用 `Integer`，`numberOfMonths` 用 `BigDecimal`**，缺 key 回 400（附註 3）。E3 的 `noOfMonths` 用 `Integer`，整數（非 600.5 之類）符合 C9。
8. **CashFlowService 在 E6**：元素為 null 或缺 `month` 時，controller 的 `toLines` 與 service 都會丟 `InvalidCashFlowRequestException`（C2 退路）；`List<@NotNull @Valid MonthDto>` 的 Bean Validation 另外也保留。
9. **C2 的「待驗證」項**：`mvn dependency:resolve` 在離線下找不到 dependency plugin，改以 `mvn -o test` 實際編譯與執行驗證依賴可解析。測試註解套件用 `unzip -l` 確認：`org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`。測試改用 JSON 字串，沒有使用 ObjectMapper，所以沒有 Jackson 3 注入問題。`HandlerMethodValidationException` 存在，可編譯。
10. 設定鍵只有 `cashflow.max-months`；其餘為 `CashFlowConstants` 常數。
11. **OQ3 已解決**：已讀 `cashflow/src/main/resources/org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties:10-18` 並原樣複製。TC-CF-064 的測試額外斷言 message 全文 `Please specify expense for May 2012.`（比 C9 的「非空」更嚴，且為真）。各 defaultText 照 `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:74-160` 抄入 `CashFlowValidationService`。與 properties 的差異：負債比 defaultText 為 `... {0} which should be lesser than the allowable value of {1}`（無 `%`、無句點），properties 為 `{0} % which is greater than allowed value of {1} %.`。expense、revenue、notes 的 defaultText 與 properties 文字相同（皆有句點）；累計與總資本／總負債的 defaultText 沒有句點、properties 有。因 properties 優先，使用者看到的是 properties 文字。
12. **E7 觸發 BR-CF-014 的推論成立**：`cashflow/src/main/java/org/mifos/platform/cashflow/ui/controller/CashFlowController.java:82` 呼叫 `getCumulativeCashFlow()`，它走 `serviceInterfaces/src/main/java/org/mifos/platform/cashflow/service/CashFlowDetail.java:53-61`，收入或支出為 null 會 NPE。E7 因此留在 C3（回 400）。
13. 數字 args（OQ2）採 `String.valueOf`（例如 `"1005.0"`），已由測試斷言。
14. 備註長度用 `String.length()`（UTF-16 單位），對應 `CashFlowValidator.java:144-151`。
15. 未使用 Boot 4 的切片測試註解；全部用 `@SpringBootTest` 加 `@AutoConfigureMockMvc`。

## 3. 可能有誤的 TC

沒有發現期望值與原始碼矛盾的 TC。需留意的非矛盾點：
- TC-CF-033：取代舊測試 #21（76／55 靠 mock `hasErrorMessages`，`cashflow/src/test/java/org/mifos/platform/cashflow/ui/model/CashFlowValidatorTest.java:143`）。新算式：支出 20+25+31=76，收入 90，累計 10、15、14。
- TC-CF-028：1001÷8=125.125，HALF_EVEN 得 125.12（`CashFlowValidator.java:90-92`）。
- TC-CF-039：1001÷8=125.125，HALF_UP 得 125.13（`cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:138-141`）。

## 4. 唯讀衝突

沒有衝突：所有檔案都是 `modernized/cashflow/` 下的新增檔案，沒有修改、刪除或改名 repo 既有檔案（根 `pom.xml`、`cashflow/**` 等）。`git status --short --ignored` 顯示只有 `target/` 被忽略，`src/main/resources` 與 `src/test/resources` 沒有被忽略的檔案。
