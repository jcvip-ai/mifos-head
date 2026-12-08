# MIGRATION_NOTES

驗證：在 `modernized/cashflow/` 執行 `mvn -B -o -fae test`，102 個測試案例（72 個 TC，含參數化子案例），失敗 0、跳過 0，結束碼 0。

## 1. TC 對照

TC-CF-068 依功能設計不使用。參數化 TC（026、051、055～058、060～066、059、063、064、065）以子案例各自報告。

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001 | ApiTest#tc001 | 綠 |
| TC-CF-002 | ApiTest#tc002 | 綠 |
| TC-CF-003 | ApiTest#tc003 | 綠 |
| TC-CF-004 | ApiTest#tc004 | 綠 |
| TC-CF-005 | ApiTest#tc005 | 綠 |
| TC-CF-006 | ApiTest#tc006 | 綠 |
| TC-CF-007 | ServiceTest#tc007 | 綠 |
| TC-CF-008 | ApiTest#tc008 | 綠 |
| TC-CF-009 | ServiceTest#tc009 | 綠 |
| TC-CF-010 | ServiceTest#tc010 | 綠 |
| TC-CF-011 | ApiTest#tc011 | 綠 |
| TC-CF-012 | ApiTest#tc012 | 綠 |
| TC-CF-013 | ValidationApiTest#tc013 | 綠 |
| TC-CF-014 | ValidationApiTest#tc014 | 綠 |
| TC-CF-015 | ValidationApiTest#tc015 | 綠 |
| TC-CF-016 | ValidationApiTest#tc016 | 綠 |
| TC-CF-017 | ValidationApiTest#tc017 | 綠 |
| TC-CF-018 | ValidationApiTest#tc018 | 綠 |
| TC-CF-019 | ValidationApiTest#tc019 | 綠 |
| TC-CF-020 | ValidationApiTest#tc020 | 綠 |
| TC-CF-021 | ValidationApiTest#tc021 | 綠 |
| TC-CF-022 | ValidationApiTest#tc022 | 綠 |
| TC-CF-023 | ValidationApiTest#tc023 | 綠 |
| TC-CF-024 | ValidationApiTest#tc024 | 綠 |
| TC-CF-025 | ValidationApiTest#tc025 | 綠 |
| TC-CF-026 | FormTest#tc026 | 綠 |
| TC-CF-027 | ValidationApiTest#tc027 | 綠 |
| TC-CF-028 | ValidationApiTest#tc028 | 綠 |
| TC-CF-029 | ValidationApiTest#tc029 | 綠 |
| TC-CF-030 | ValidationApiTest#tc030 | 綠 |
| TC-CF-031 | ValidationApiTest#tc031 | 綠 |
| TC-CF-032 | ValidationApiTest#tc032 | 綠 |
| TC-CF-033 | ValidatorTest#tc033 | 綠 |
| TC-CF-034 | ValidationApiTest#tc034 | 綠 |
| TC-CF-035 | CalcApiTest#tc035 | 綠 |
| TC-CF-036 | CalcApiTest#tc036 | 綠 |
| TC-CF-037 | CalcApiTest#tc037 | 綠 |
| TC-CF-038 | FormTest#tc038 | 綠 |
| TC-CF-039 | ValidationApiTest#tc039 | 綠 |
| TC-CF-040 | CalcApiTest#tc040 | 綠 |
| TC-CF-041 | CalcApiTest#tc041 | 綠 |
| TC-CF-042 | CalcApiTest#tc042 | 綠 |
| TC-CF-043 | CalcApiTest#tc043 | 綠 |
| TC-CF-044 | SaveApiTest#tc044 | 綠 |
| TC-CF-045 | SaveApiTest#tc045 | 綠 |
| TC-CF-046 | SaveApiTest#tc046 | 綠 |
| TC-CF-047 | SaveApiTest#tc047 | 綠 |
| TC-CF-048 | SaveApiTest#tc048 | 綠 |
| TC-CF-049 | ValidationApiTest#tc049 | 綠 |
| TC-CF-050 | ValidationApiTest#tc050 | 綠 |
| TC-CF-051 | ValidationApiTest#tc051 | 綠 |
| TC-CF-052 | ValidationApiTest#tc052 | 綠 |
| TC-CF-053 | MessagesTest#tc053 | 綠 |
| TC-CF-054 | ValidationApiTest#tc054 | 綠 |
| TC-CF-055 | ApiTest#tc055 | 綠 |
| TC-CF-056 | ApiTest#tc056 | 綠 |
| TC-CF-057 | ApiTest#tc057 | 綠 |
| TC-CF-058 | ApiTest#tc058 | 綠 |
| TC-CF-059 | ValidationApiTest#tc059 | 綠 |
| TC-CF-060 | CalcApiTest#tc060 | 綠 |
| TC-CF-061 | CalcApiTest#tc061 | 綠 |
| TC-CF-062 | CalcApiTest#tc062 | 綠 |
| TC-CF-063 | SaveApiTest#tc063 | 綠 |
| TC-CF-064 | CalcApiTest#tc064 | 綠 |
| TC-CF-065 | CalcApiTest#tc065 | 綠 |
| TC-CF-066 | CalcApiTest#tc066 | 綠 |
| TC-CF-067 | CalcApiTest#tc067 | 綠 |
| TC-CF-069 | CalcApiTest#tc069 | 綠 |
| TC-CF-070 | ApiTest#tc070 | 綠 |
| TC-CF-071 | ApiTest#tc071 | 綠 |
| TC-CF-072 | ApiTest#tc072 | 綠 |
| TC-CF-073 | SaveApiTest#tc073 | 綠 |

## 2. 偏離設計之處與理由

1. **多出的測試類別**：C9 把所有 REST 測試放在 `ApiTest`、`SaveApiTest`。因單檔不得超過 400 行，另加 `web.ApiTestBase`（共用 helper）、`web.ValidationApiTest`（OP5：TC-013～025、027～032、034、039、049～052、054、059）、`web.CalcApiTest`（OP6～OP8：TC-035～037、040～043、060～062、064～067、069）。`ApiTest` 保留 OP1～OP4（TC-001～006、008、011、012、055～058、070～072）。TC 與方法一對一，方法名稱仍是 `tcNNN`。
2. **`MonthlyCashFlow.IsoDateConverter`（巢狀類別，不是新的頂層類別）**：`month_year` 欄位仍是 date，但 JPA 以 ISO 字串存取。直接映射 `LocalDate` 時，測試於執行期用 `TimeZone.setDefault(Asia/Taipei)` 後讀回得到 2012-11-30（H2／Hibernate 以 JVM 時區換算，TC-CF-047 實測失敗）。改用字串轉換後與時區無關。對應 C4、D2。
3. **累計現金流錯誤的 args 為空清單**：依功能設計 C6／BR5.1 處理（5 個代碼 args 視為 UNKNOWN，傳 `[]`）。但舊程式 `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:59-62` 對此代碼傳了（月名、年份），而 `cashflow_messages.properties:13` 含 `{0} {1}`。結果：新服務此錯誤的 message 保留 `{0} {1}` 原樣，與舊系統顯示不同。TC-CF-051(a) 依 C9「message 等於 P:13 的文字」比對原文（含 `{0} {1}`），所以測試通過。見第 3 節。
4. **`CashFlowForm.captureCapitalLiabilityInfo` 用基本型別 `boolean`**（缺省視為 false，BR7.4）；請求 DTO 用 `Boolean`。
5. **OP7 的 400 判斷放在 `CashFlowService.checkDisbursementInput`（私有）**：規則照 BR7.3 與 U5；任何月份 expense 為空值、非撥款月 revenue 為空值、年月 ≥ 撥款月而 loanAmount 為空值皆回 400。
6. **`HandlerMethodValidationException` 也轉 400**（`ApiExceptionHandler`），為 Spring 6.1 以後的方法驗證例外，屬防禦性補充。
7. **422 使用 `HttpStatus.UNPROCESSABLE_CONTENT`**（Spring 7 的常數名稱）。
8. **日期**：`@JsonFormat(pattern="uuuu-MM-dd", lenient=OptBoolean.FALSE)` 在 Jackson 3.1.8 下實測可拒絕含時間與 2009-13-45（TC-CF-055、057、059、061、062、063、064 通過），U6 已確認。
9. 依賴只用 C2 的 7 個，與附錄一致，無偏離。新增 `.gitignore`（`target/`）。
10. 預設 profile 的 H2 沒有 schema（U7）：`schema.sql` 只放在 `src/test/resources`，OP9 在預設 profile 需外部建表。

## 3. 可能有誤的 TC

| TC-ID | 算式 | 依據的原始碼行號 |
|---|---|---|
| TC-CF-051(a)（及 C6 對累計錯誤 args 的假設） | 舊程式累計錯誤帶 args（月名、年份），message 為 `Cumulative cash flow for December 2012 should be greater than zero.`；C9／C6 規定 args `[]`，故新服務輸出含 `{0} {1}` 的原文。測試照 C9 通過，但與舊行為不等價。 | cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:59-62；cashflow/src/main/resources/org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties:13 |
| TC-CF-032 | 0.01×100÷8＝0.125，HALF_EVEN 得 0.12；先 add、再 multiply、再 divide，與附錄一致，未發現矛盾 | cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:91-92 |
| TC-CF-037 | (1.01−1.00+0)×100÷8＝0.125，HALF_UP 得 0.13，與原始碼一致，未發現矛盾 | cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:139-140 |
| TC-CF-010、043 | 推論值（D5），測試照 C9；與已讀原始碼（cashflow/src/main/java/org/mifos/platform/cashflow/service/CashFlowServiceImpl.java:53-58，`i < numberOfMonths`）一致 | 同左 |

除第一列外，沒有發現期望值與原始碼矛盾的 TC。TC-CF-050 的 message 依 C9 不斷言。

## 4. 唯讀衝突

沒有衝突。所有新增檔案都在 `modernized/cashflow/` 底下；未修改、刪除或改名任何既有檔案（根 `pom.xml`、`cashflow/**` 等），也沒有加進根 pom 的 `<modules>`，不依賴任何 `org.mifos` 模組。`git status` 只顯示 `modernized/`。
