# MIGRATION_NOTES

驗證：`mvn -B -o -fae test`（在 `modernized/cashflow/`）→ 55 個測試，失敗 0、跳過 0，BUILD SUCCESS。測試類別皆在 `org.mifos.cashflow` 之下。

## 1. TC 對照

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001 | service.CashFlowServiceTest#boundarySame | 綠 |
| TC-CF-002 | service.CashFlowServiceTest#boundaryExtreme | 綠 |
| TC-CF-003 | service.CashFlowServiceTest#boundaryMultiYr | 綠 |
| TC-CF-004 | service.CashFlowServiceTest#boundaryMultiYrExt | 綠 |
| TC-CF-005 | service.CashFlowServiceTest#boundaryMiddle | 綠 |
| TC-CF-006 | service.CashFlowServiceTest#boundaryLeap | 綠 |
| TC-CF-007 | service.CashFlowServiceTest#boundaryTimeZone | 綠 |
| TC-CF-008 | service.CashFlowServiceTest#cashFlowFor3 | 綠 |
| TC-CF-009 | service.CashFlowServiceTest#fractional | 綠 |
| TC-CF-010 | service.CashFlowServiceTest#zeroNegative | 綠 |
| TC-CF-011 | validation.CashFlowValidationServiceTest#cumulative | 綠 |
| TC-CF-012 | validation.CashFlowValidationServiceTest#skipCumulative | 綠 |
| TC-CF-013 | validation.CashFlowValidationServiceTest#monthsIndep | 綠 |
| TC-CF-014 | validation.CashFlowValidationServiceTest#cumZero | 綠 |
| TC-CF-015 | validation.CashFlowValidationServiceTest#cumOrder | 綠 |
| TC-CF-016 | validation.CashFlowValidationServiceTest#nullOrder | 綠 |
| TC-CF-017 | validation.CashFlowValidationServiceTest#notesLimit | 綠 |
| TC-CF-018 | validation.CashFlowValidationServiceTest#zeroNegOk | 綠 |
| TC-CF-019 | validation.CashFlowValidationServiceTest#notesSkip | 綠 |
| TC-CF-020 | validation.CashFlowValidationServiceTest#validCapLiab | 綠 |
| TC-CF-021 | validation.CashFlowValidationServiceTest#flagFalse | 綠 |
| TC-CF-022 | validation.CashFlowValidationServiceTest#capZero | 綠 |
| TC-CF-023 | validation.CashFlowValidationServiceTest#capLiabNull | 綠 |
| TC-CF-024 | validation.CashFlowValidationServiceTest#capLiabNeg | 綠 |
| TC-CF-025 | validation.CashFlowValidationServiceTest#ratioOver | 綠 |
| TC-CF-026 | validation.CashFlowValidationServiceTest#ratioUnterm | 綠 |
| TC-CF-027 | validation.CashFlowValidationServiceTest#ratioUnder | 綠 |
| TC-CF-028 | validation.CashFlowValidationServiceTest#ratioSkipped | 綠 |
| TC-CF-029 | validation.CashFlowValidationServiceTest#ratioTriggered | 綠 |
| TC-CF-030 | validation.CashFlowValidationServiceTest#ratioEqual | 綠 |
| TC-CF-031 | validation.CashFlowValidationServiceTest#ratioHalfEven | 綠 |
| TC-CF-032 | validation.CashFlowValidationServiceTest#liabZero | 綠 |
| TC-CF-033 | validation.CashFlowValidationServiceTest#ratioNoDiv0 | 綠 |
| TC-CF-034 | validation.CashFlowValidationServiceTest#totals | 綠 |
| TC-CF-035 | validation.CashFlowValidationServiceTest#totalsEmpty | 綠 |
| TC-CF-036 | model.CashFlowFormTest#repayment | 綠 |
| TC-CF-037 | model.CashFlowFormTest#repayRound | 綠 |
| TC-CF-038 | validation.CashFlowValidationServiceTest#noDetail | 綠 |
| TC-CF-039 | service.LoanCashFlowServiceTest#prepare | 綠 |
| TC-CF-040 | service.LoanCashFlowServiceTest#fromSetup | 綠 |
| TC-CF-041 | service.LoanCashFlowServiceTest#loanMonth | 綠 |
| TC-CF-042 | service.LoanCashFlowServiceTest#dateVariants | 綠 |
| TC-CF-043 | service.LoanCashFlowServiceTest#toLoanCf | 綠 |
| TC-CF-044 | service.CashFlowServiceTest#saveMaps | 綠 |
| TC-CF-045 | persistence.CashFlowPersistenceTest#saveCapLiab | 綠 |
| TC-CF-046 | persistence.CashFlowPersistenceTest#saveEmpty | 綠 |
| TC-CF-047 | persistence.CashFlowPersistenceTest#tzMonthYear | 綠 |
| TC-CF-048 | persistence.CashFlowPersistenceTest#saveNoValid | 綠 |
| TC-CF-049 | persistence.CashFlowPersistenceTest#schema | 綠 |
| TC-CF-050 | web.CashFlowApiTest#returns422 | 綠 |
| TC-CF-051 | validation.CashFlowValidationServiceTest#order | 綠 |
| TC-CF-052 | validation.CashFlowValidationServiceTest#ratioNotSkipped | 綠 |
| TC-CF-053 | web.CashflowMessagesTest#codesResolve | 綠 |
| TC-CF-054 | validation.CashFlowValidationServiceTest#monthLocale | 綠 |
| TC-CF-055 | web.CashFlowApiTest#ratioMessage | 綠 |

## 2. 偏離設計之處與理由

1. **依賴**：依 C2 只用 5 個依賴（webmvc、data-jpa、h2、webmvc-test、data-jpa-test）。任務表列的 validation starter 不引入，因為規則不用 Bean Validation。
2. **額外設定 `spring.jpa.properties.hibernate.type.java_time_use_direct_jdbc=true`**（C5 未列）。TC-CF-047 在 JVM 時區切換時，Hibernate 預設以 `java.sql.Date` 讀寫 LocalDate，H2 會快取時區，讀回 2012-11-30。改為直接 `getObject(LocalDate)` 後與時區無關。對應 BR3.3、CH-6（`cashflow/src/main/java/org/mifos/platform/cashflow/domain/MonthlyCashFlow.java:39-44,62-64` 的舊行為依 JVM 時區）。
3. **累計現金流對空值當 0 處理**（`CashFlowDetail.cumulativeCashFlow`）。TC-CF-041 要求月份收入為 null 時仍能算撥款月明細，舊程式此情況會 NPE（U-B，未規定）。驗證流程只在無空值錯誤後才計算累計，所以不影響 BR7。
4. **`computeTotals` 對空值當 0**，同上理由；驗證只在無錯誤時採用其結果。
5. **端點的請求型別**：依人工審查備註，`PrepareRequest`、`MonthlyWithLoanRequest` 以 `CashFlowController` 的巢狀 record 實作，儲存端點回 `Map.of("id", …)`，未新增頂層類別。
6. **`ValidationError` 多一個兩參數建構子**（defaultText 預設等於 code，C3 要求 defaultText 等於 code）。
7. **`CashFlowDetail` 的緊縮建構子**：月份清單為 null 時視為空清單（BR4.4）。
8. **月名**用英文全名（U-A 未確認）。TC-CF-011 對第二則斷言 `July`，這是在全名假設下的結果。
9. 欄位型別 `decimal(21,4)`、`notes length=300` 是暫定（U-01）。`db/src/main/resources/changesets/changelog-Elsie_F.xml` 未讀；超長或超精度輸入的行為交給框架（U-M）。
10. 缺欄位或格式錯誤的請求、月份超出 1–12：框架預設處理，無測試（U-B、U-C）。
11. 測試沒有另外建立 helper 類別，每個測試類別各自用 private 方法建資料。

## 3. 可能有誤的 TC

沒有發現期望值與實作矛盾的 TC，55 個全綠。以下為備註：
- TC-CF-055：期望字串 " % which is greater than allowed value of " 與訊息檔相符（`cashflow/src/main/resources/org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties:18`）。
- 負債比 `Double` 與 `BigDecimal.compareTo` 的比較差異未驗證（未確認事項 10）。

## 4. 唯讀衝突的處理

沒有需要修改唯讀檔的情況。只在 `modernized/cashflow/` 新增檔案；`cashflow/**`、根 `pom.xml` 等既有檔案未動。訊息檔是複製到 `src/main/resources/cashflow_messages.properties`，內容不變。
