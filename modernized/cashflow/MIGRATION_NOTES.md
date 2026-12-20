# MIGRATION_NOTES

驗證指令：`mvn -B -o -fae test`（在 `modernized/cashflow/`）→ 45 個測試，失敗 0、錯誤 0、跳過 0，BUILD SUCCESS。

## 1. TC 對照

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001 | org.mifos.cashflow.service.CashFlowPeriodServiceTest#boundarySameStartAndEnd | 綠 |
| TC-CF-002 | org.mifos.cashflow.service.CashFlowPeriodServiceTest#boundarySpanningYears | 綠 |
| TC-CF-003 | org.mifos.cashflow.service.CashFlowPeriodServiceTest#boundaryIgnoresTime | 綠 |
| TC-CF-004 | org.mifos.cashflow.service.CashFlowPeriodServiceTest#cashFlowForRows | 綠 |
| TC-CF-005 | org.mifos.cashflow.service.CashFlowPeriodServiceTest#cashFlowForCount | 綠 |
| TC-CF-006 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#nullExpenseAndRevenue | 綠 |
| TC-CF-007 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#notesBoundary | 綠 |
| TC-CF-008 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#monthlyErrorOrder | 綠 |
| TC-CF-009 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#zeroAndNegativeAccepted | 綠 |
| TC-CF-010 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#ratioNotSkipped | 綠 |
| TC-CF-011 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#capitalLiabilityOk | 綠 |
| TC-CF-012 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#totalCapitalZero | 綠 |
| TC-CF-013 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#capitalLiabilityNull | 綠 |
| TC-CF-014 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#capitalLiabilityNegative | 綠 |
| TC-CF-015 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#ratioPreconditions | 綠 |
| TC-CF-016 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#ratioGreaterOrEqual | 綠 |
| TC-CF-017 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#ratioRoundingNoException | 綠 |
| TC-CF-018 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#ratioHalfEvenBoundary | 綠 |
| TC-CF-019 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#liabilityBoundary | 綠 |
| TC-CF-020 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#cumulativePositive | 綠 |
| TC-CF-021 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#cumulativeZeroBoundary | 綠 |
| TC-CF-022 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#cumulativeIgnoresOrder | 綠 |
| TC-CF-023 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#cumulativeSkipped | 綠 |
| TC-CF-024 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#totalsWhenNoError | 綠 |
| TC-CF-025 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#totalsNullWhenErrors | 綠 |
| TC-CF-026 | org.mifos.cashflow.calc.CashFlowCalculatorTest#repaymentCapacityAndBalance | 綠 |
| TC-CF-027 | org.mifos.cashflow.service.CashFlowFormAssemblerTest#assembleFromDetail | 綠 |
| TC-CF-028 | org.mifos.cashflow.service.LoanCashFlowServiceTest#prepareForm | 綠 |
| TC-CF-029 | org.mifos.cashflow.service.LoanCashFlowServiceTest#formFromDates | 綠 |
| TC-CF-030 | org.mifos.cashflow.service.LoanCashFlowServiceTest#adjustForLoan | 綠 |
| TC-CF-031 | org.mifos.cashflow.service.LoanCashFlowServiceTest#toLoanAccountCashFlow | 綠 |
| TC-CF-032 | org.mifos.cashflow.service.CashFlowStorageServiceTest#saveReturnsId | 綠 |
| TC-CF-033 | org.mifos.cashflow.service.CashFlowStorageServiceTest#saveCapitalAndLiability | 綠 |
| TC-CF-034 | org.mifos.cashflow.service.CashFlowStorageServiceTest#emptyDetailsAndNoValidation | 綠 |
| TC-CF-035 | org.mifos.cashflow.service.CashFlowStorageServiceTest#monthStoredWithoutTimezoneShift | 綠 |
| TC-CF-036 | org.mifos.cashflow.persistence.CashFlowMappingTest#tableAndColumnStructure | 綠 |
| TC-CF-037 | org.mifos.cashflow.web.CashFlowApiTest#messageEnglishMonthPlainYear | 綠 |
| TC-CF-038 | org.mifos.cashflow.validation.CashFlowValidationServiceTest#nineCodesVerbatim | 綠 |
| TC-CF-039 | org.mifos.cashflow.web.CashFlowApiTest#validateReturns422Or200 | 綠 |
| TC-CF-040 | org.mifos.cashflow.web.CashFlowApiTest#invalidRequestReturns400 | 綠 |
| TC-CF-041 | org.mifos.cashflow.web.CashFlowApiTest#nullLoanAmountReturns400 | 綠 |
| TC-CF-042 | org.mifos.cashflow.web.CashFlowApiTest#allEndpointsMapped | 綠 |
| TC-CF-043 | org.mifos.cashflow.web.CashFlowScopeTest#noWebFlowOnlySixEndpoints | 綠 |
| TC-CF-044 | org.mifos.cashflow.web.CashFlowScopeTest#noFrontendLimits | 綠 |
| TC-CF-045 | org.mifos.cashflow.web.CashFlowScopeTest#onlyDefaultLocale | 綠 |

## 2. 偏離設計之處與理由

1. **TC-CF-035 的時區問題與修法**：第一版實作在 JVM 時區切到 Asia/Taipei 時讀回 2012-04-30（紅燈）。原因是 Hibernate 預設用 `java.sql.Date` 綁定 `LocalDate`，會受 JVM 時區影響。我修實作，沒有改測試：在 `application.properties` 加 `spring.jpa.properties.hibernate.type.java_time_use_direct_jdbc=true`，讓 Hibernate 直接用 `LocalDate` 做 JDBC 綁定。這一行不在附錄 C7 的設定鍵清單內，依據是 FR4.2／BR4.3（只存日期，不做時區轉換；舊行為見 `cashflow/src/main/java/org/mifos/platform/cashflow/domain/MonthlyCashFlow.java:39-44,62-64`）。
2. **CashFlowCalculator 的方法**：附錄 C6 只列 `cumulativeCashFlow` 與 `indebtednessRatio`，我另加 `repaymentCapacity(totalRevenues, totalExpenses, loanAmount, totalInstallment)` 與 `totalBalance`，TC-CF-026 需要這兩個內部函式（依據 `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:134-141`）。`cumulativeCashFlow` 與 `indebtednessRatio` 為 public，因為驗證服務在另一個套件。
3. **calc 套件依賴 web 套件**：累計計算遇到收入或支出為 null 時丟 `InvalidRequestException`（BR7.3，舊行為為 NPE，見 `serviceInterfaces/src/main/java/org/mifos/platform/cashflow/service/CashFlowDetail.java:53-61`）。C3 白名單沒有其他例外類別，所以直接用 web 套件的那個。
4. **LoanAccountCashFlowDto.Month**：端點 6 的回應需要 `{dateTime, cumulativeCashFlow}` 巢狀結構，沒有新增類別，做成 `LoanAccountCashFlowDto` 內的巢狀 record。
5. **CashFlowFormAssembler.assemble 的簽名**：`assemble(items, totalCapital, totalLiability, capture, loanAmount, ratio)`；`items == null` 代表「沒有明細」（總資本、總負債為 0，月份清單空）。依據 BR5.1 與 `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:53-87`（`cashFlowDetail == null` 時回 ZERO 與空清單）。
6. **TC-CF-029**：測試呼叫 `formFromDates` 兩次，結果相同。`FormRequest` 沒有 `repaymentCapacity` 欄位，所以無法在輸入帶 999 與 0；「不使用 repaymentCapacity」靠 API 不提供該欄位來保證。
7. **TC-CF-024**：直接呼叫套件私有的 `computeTotals`（C6 指定），不經過 `validate`。
8. **TC-CF-032**：同一個方法內先用 Mockito 替身斷言回傳 10，再用 H2 斷言讀回一致。
9. **POST /api/cashflow/validate 的 422**：用 `HttpStatus.UNPROCESSABLE_CONTENT`（Spring 7 的名稱），值為 422。
10. **訊息文字**：`cashFlowForm.indebtednessRatio.more.than.allowed` 的 message 用 MessageFormat 帶入 Double，數字呈現（例如千分位）未斷言（U-08）。備註長度訊息文字固定為 properties 裡的「300 characters」，不隨 `cashflow.notes-max-length` 改變（與舊程式相同，`cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:144-151`）。
11. **額外檔案**：`modernized/cashflow/.gitignore`（`!*.properties`、`!*.sql`）。沒有新增 C3 以外的 Java 類別。
12. **依賴**：只用 C2 的 7 個依賴；沒有與 C2 衝突的地方。Jackson 3 與 `jsonPath` 可用；測試直接用 JSON 字串與 `com.jayway.jsonpath.JsonPath`，沒有用 `ObjectMapper`。
13. **GET 不存在的 id 回 404**：需求未寫，依附錄 C5 實作（待確認）。GET 路徑為 `/api/cashflow/{id:\d+}`。
14. **400 的 field**：JSON 格式錯誤時 `field` 為 `body`；儲存時月份 dateTime 為 null 時為 `monthlyCashFlows[i].dateTime`。
15. **properties 檔**：從 `cashflow/src/main/resources/org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties:10-18` 原樣複製（讀得到原檔，所以 C1 的備援文字不需要用）。

## 3. 可能有誤的 TC

沒有確定與原始碼矛盾的 TC，45 個全綠。下列兩項是測試輸入有疑義，已照 C9 與 stories 原文寫測試並在此列出：

| TC-ID | 算式 | 依據 |
|---|---|---|
| TC-CF-024 | stories 的月份值（收入 30/20/5、支出 10/20/46）若走完整 `validate`，累計為 20、20、−21，會產生累計錯誤，totals 為 null。所以測試呼叫 `computeTotals`（等同舊測試的 stub），得到 76 與 55。TC-CF-025(b) 用同樣月份驗證完整流程。 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:49-55,66-76` |
| TC-CF-015 | 「資本與負債來源缺少」我解讀為總資本與總負債都為 null；舊測試輸入未讀到（U-L1、U-03）。此變化只斷言沒有 `more.than.allowed`，不論是否有其他錯誤。 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:101-104`；`serviceInterfaces/src/main/java/org/mifos/platform/cashflow/service/CashFlowDetail.java:79-81` |

另外，TC-CF-022 兩則累計錯誤的先後未確認（U-ORD），測試只斷言內容與數量，不斷言順序。

## 4. 唯讀衝突

沒有衝突。所有變更都是 `modernized/cashflow/` 底下的新檔案；沒有修改、刪除或改名 repo 既有檔案（根 `pom.xml`、`cashflow/**` 等）。舊 `cashflow/` 模組只被讀取當行為依據。新專案以自己的 `pom.xml`（parent 為 spring-boot-starter-parent 4.2.0）獨立建置，沒有登記到根 pom，也不依賴 org.mifos 模組。
