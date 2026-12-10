# MIGRATION_NOTES

驗證指令：`cd modernized/cashflow && mvn -B -o -fae test` → 139 個測試（62 個 TC，其中多組參數者各自報告），失敗 0、錯誤 0、跳過 0，BUILD SUCCESS。
沒有 `@Disabled`、assume、條件略過；pom 沒有 skipTests、testFailureIgnore 或排除設定。

## 1. TC 對照

類別縮寫：P＝`org.mifos.cashflow.web.CashFlowPeriodApiTest`、V＝`...web.CashFlowValidationApiTest`、C＝`...web.CashFlowCalculationApiTest`、E＝`...web.CashFlowErrorModelApiTest`、S＝`org.mifos.cashflow.persistence.CashFlowPersistenceTest`、U＝`org.mifos.cashflow.service.CashFlowCalculatorTest`。方法名即 `tcNNN`。

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001～005 | P#tc001～tc005 | 綠 |
| TC-CF-006、007、008 | P#tc006、tc007、tc008 | 綠 |
| TC-CF-009、011、013、014（參數化） | P#tc009、tc011、tc013、tc014 | 綠 |
| TC-CF-010、012 | P#tc010、tc012 | 綠 |
| TC-CF-058、062 | P#tc058、tc062 | 綠 |
| TC-CF-015～017 | V#tc015～tc017 | 綠 |
| TC-CF-018～023 | V#tc018～tc023 | 綠 |
| TC-CF-024～033 | V#tc024～tc033 | 綠 |
| TC-CF-035、056、057、060 | V#tc035、tc056、tc057、tc060 | 綠 |
| TC-CF-034 | U#tc034 | 綠 |
| TC-CF-036～041 | C#tc036～tc041 | 綠 |
| TC-CF-042～046 | C#tc042～tc046 | 綠 |
| TC-CF-059、061 | C#tc059、tc061 | 綠 |
| TC-CF-047～051 | S#tc047～tc051 | 綠 |
| TC-CF-052～055 | E#tc052～tc055 | 綠 |

一列多組參數的 TC（009、011、013、014、018、020、022、023、027、032、033、037、038、040、041、045、051、052、053、054、057、058、059、060、061）寫成 `@ParameterizedTest`，每個子案例各自報告。TC-CF-060 為 16 格（明細列「缺席或 null」只用「缺席」表達）；TC-CF-061 為 3 個操作 × 4 種狀態＝12 格。

## 2. 偏離設計之處與理由

1. **額外的測試輔助類別** `org.mifos.cashflow.web.ApiSupport`（只在 src/test，只有 JSON 字串組裝與斷言工具，無業務邏輯）。C3 只列六個測試類別；為避免六個檔重複同樣的工具程式碼、並維持單檔 400 行內而新增。
2. **`CashFlowDtos` 的回應 record**（`BoundaryView`、`FormView`、`TotalsView`、`IdView`、`RepaymentView`、`CumulativeView`、`LoanAccountView`、`ErrorItem`、`ErrorBody`）與各請求 record 都是 `CashFlowDtos` 的巢狀類別，沒有新增頂層類別。
3. **月份存取以 ISO 字串轉換（`MonthlyCashFlowEntity.IsoDateConverter`，巢狀類別）**。C4 原設計是直接把 `LocalDate` 對映到 DATE。實測 TC-CF-051 在 `Asia/Taipei` 時，直接對映會把 2012-01-01 存成 2011-12-31：H2 連線的 session 時區在連線建立時固定，與之後切換的 JVM 預設時區不一致。`hibernate.jdbc.time_zone=UTC` 也無法解決。改以 `yyyy-MM-dd` 字串與 DATE 欄位互轉後，與時區完全無關（BR5.2）。欄位在資料庫中仍是 DATE。
4. **`CashFlowBoundary.numberOfMonths` 用 `long`**，`startMonth`、`startYear` 為 `int`。極端日期（如 `LocalDate.MIN`）的月數差會超過 int；`DateTimeException` 仍回 400。
5. **`cashFlowFor` 的月數上限比較用 double**：`ceil(numberOfMonths) > maxMonths`（600.5 → 601 → 400）；這樣極大的 numberOfMonths 不會因為轉 int 溢位。
6. **OP7 的 null 處理**：先以撥款月（同年月）revenue 為 null → 當 0 正規化，再算累計；其餘 null 由累計計算拋 `InvalidRequestException`（400）。依據 BR2.2、BR4.4、BR4.5。
7. **訊息 key 對照**：已讀舊檔 `cashflow/src/main/resources/org/mifos/platform/cashflow/ui/localizedProperties/cashflow_messages.properties:10-18`，確認所有 key 與錯誤代碼逐字相同（`CashFlowForm.monthlyCashFlows.expense/.revenue/.notes` 首字大寫 C；其餘 `cashFlowForm.…` 首字小寫 c），所以 `ErrorBodyFactory` 的代碼→key 對照表是恆等。訊息檔已逐字複製到 `src/main/resources/cashflow_messages.properties`（`cmp` 確認相同）。UNKNOWN 的樣板（CUM、CAPN、CAP0、LIABN、LIABNEG、IND）都已由該檔取得：CUM 為 `Cumulative cash flow for {0} {1} should be greater than zero.`（`:13`）。測試仍只對 CUM 斷言 code 與 args（照 C0），IND 只斷言前後綴。
8. **例外處理**：`ApiExceptionHandler` 的兜底 `Exception` 若是 Spring 的 `ErrorResponse`（404、405、415 等）則維持原狀態碼，不轉成 500（核准附註 3）。`HandlerMethodValidationException` 套件確認為 `org.springframework.web.method.annotation`（`spring-web-7.1.0.jar`，`unzip -l` 查證）。
9. **依賴**：只用白名單內的 7 個依賴；沒有偏離 C2。
10. **IND 比較用 double**：`rate.doubleValue() >= allowedRatio`，與舊程式 `VAL:93`（`Double >= Double`）一致；args 為 `String.valueOf(double)`。
11. **OP5、OP7、OP8 清單缺席視同空清單**是推論，不是舊系統實測（舊 `SVC:76-89`、`CTL:50-64`、`CTL:75-113` 沒有 null 清單處理）。
12. 舊 `CashFlowValidator` 的 `validateCumulativeCashFlow` 在迴圈中新增錯誤，但「是否略過」只在迴圈前判斷一次（`VAL:49-55`）；實作保持一致。

## 3. 可能有誤的 TC

無。所有 TC 的期望值都照 C9 / stories 原樣寫成測試，且與原始碼比對後沒有發現矛盾，測試全綠。可由人工推翻的推論類期望值（舊系統無實測）：

| TC-ID | 算式 | 依據 |
|---|---|---|
| TC-CF-017 | 累計 0、−11 皆 ≤ 0 → CUM(January)、CUM(February) | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:49-64` |
| TC-CF-033d | 1×100÷160＝0.625，HALF_EVEN → 0.62 | `CashFlowValidator.java:91-92` |
| TC-CF-037a | 0.625 HALF_UP → 0.63 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:134-141` |
| TC-CF-034 | 經 OP4 達不到（末月累計 −21 會出 CUM），故在單元層直接測 `computeTotals` | `CashFlowValidator.java:66-76` |
| TC-CF-050、061 | 清單缺席或空時資本、負債為 null（複製在逐月迴圈內） | `cashflow/src/main/java/org/mifos/platform/cashflow/service/CashFlowServiceImpl.java:78-82`（舊行為對 null 清單無處理） |

## 4. 唯讀衝突的處理

上游沒有要求修改任何唯讀檔案。所有變更都只在 `modernized/cashflow/` 之下（新增檔案）；根 `pom.xml`、`cashflow/**` 與其他模組一個字都沒動。舊訊息檔只讀取，內容複製成新檔。
`modernized/cashflow/.gitignore` 含 `!*.sql`、`!*.properties`、`!*.yml`；`git status --short --ignored` 顯示只有 `target/` 被忽略，`src/test/resources/schema.sql` 與其他資源檔都未被排除。
