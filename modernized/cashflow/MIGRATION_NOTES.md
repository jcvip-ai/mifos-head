# MIGRATION_NOTES

驗證指令：`mvn -B -o -fae test`（在 `modernized/cashflow/`）。結果：93 個測試（62 個 TC；TC-051 為 2 個子案例、TC-060 為 20 個、TC-061 為 12 個），失敗 0、錯誤 0、跳過 0，BUILD SUCCESS。

## 1. TC 對照

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001 | CashFlowPeriodApiTest#tc001 | 綠 |
| TC-CF-002 | CashFlowPeriodApiTest#tc002 | 綠 |
| TC-CF-003 | CashFlowPeriodApiTest#tc003 | 綠 |
| TC-CF-004 | CashFlowPeriodApiTest#tc004 | 綠 |
| TC-CF-005 | CashFlowPeriodApiTest#tc005 | 綠 |
| TC-CF-006 | CashFlowPeriodApiTest#tc006 | 綠 |
| TC-CF-007 | CashFlowPeriodApiTest#tc007 | 綠 |
| TC-CF-008 | CashFlowPeriodApiTest#tc008 | 綠 |
| TC-CF-009 | CashFlowPeriodApiTest#tc009 | 綠 |
| TC-CF-010 | CashFlowPeriodApiTest#tc010 | 綠 |
| TC-CF-011 | CashFlowPeriodApiTest#tc011 | 綠 |
| TC-CF-012 | CashFlowPeriodApiTest#tc012 | 綠 |
| TC-CF-013 | CashFlowPeriodApiTest#tc013 | 綠 |
| TC-CF-014 | CashFlowPeriodApiTest#tc014 | 綠 |
| TC-CF-015 | CashFlowValidationApiTest#tc015 | 綠 |
| TC-CF-016 | CashFlowValidationApiTest#tc016 | 綠 |
| TC-CF-017 | CashFlowValidationApiTest#tc017 | 綠 |
| TC-CF-018 | CashFlowValidationApiTest#tc018 | 綠 |
| TC-CF-019 | CashFlowValidationApiTest#tc019 | 綠 |
| TC-CF-020 | CashFlowValidationApiTest#tc020 | 綠 |
| TC-CF-021 | CashFlowValidationApiTest#tc021 | 綠 |
| TC-CF-022 | CashFlowValidationApiTest#tc022 | 綠 |
| TC-CF-023 | CashFlowValidationApiTest#tc023 | 綠 |
| TC-CF-024 | CashFlowValidationApiTest#tc024 | 綠 |
| TC-CF-025 | CashFlowValidationApiTest#tc025 | 綠 |
| TC-CF-026 | CashFlowValidationApiTest#tc026 | 綠 |
| TC-CF-027 | CashFlowValidationApiTest#tc027 | 綠 |
| TC-CF-028 | CashFlowValidationApiTest#tc028 | 綠 |
| TC-CF-029 | CashFlowValidationApiTest#tc029 | 綠 |
| TC-CF-030 | CashFlowValidationApiTest#tc030 | 綠 |
| TC-CF-031 | CashFlowValidationApiTest#tc031 | 綠 |
| TC-CF-032 | CashFlowValidationApiTest#tc032 | 綠 |
| TC-CF-033 | CashFlowValidationApiTest#tc033 | 綠 |
| TC-CF-034 | CashFlowCalculatorTest#tc034 | 綠 |
| TC-CF-035 | CashFlowValidationApiTest#tc035 | 綠 |
| TC-CF-036 | CashFlowCalculationApiTest#tc036 | 綠 |
| TC-CF-037 | CashFlowCalculationApiTest#tc037 | 綠 |
| TC-CF-038 | CashFlowCalculationApiTest#tc038 | 綠 |
| TC-CF-039 | CashFlowCalculationApiTest#tc039 | 綠 |
| TC-CF-040 | CashFlowCalculationApiTest#tc040 | 綠 |
| TC-CF-041 | CashFlowCalculationApiTest#tc041 | 綠 |
| TC-CF-042 | CashFlowCalculationApiTest#tc042 | 綠 |
| TC-CF-043 | CashFlowCalculationApiTest#tc043 | 綠 |
| TC-CF-044 | CashFlowCalculationApiTest#tc044 | 綠 |
| TC-CF-045 | CashFlowCalculationApiTest#tc045 | 綠 |
| TC-CF-046 | CashFlowCalculationApiTest#tc046 | 綠 |
| TC-CF-047 | CashFlowPersistenceTest#tc047 | 綠 |
| TC-CF-048 | CashFlowPersistenceTest#tc048 | 綠 |
| TC-CF-049 | CashFlowPersistenceTest#tc049 | 綠 |
| TC-CF-050 | CashFlowPersistenceTest#tc050 | 綠 |
| TC-CF-051 | CashFlowPersistenceTest#tc051 | 綠 |
| TC-CF-052 | CashFlowErrorModelApiTest#tc052 | 綠 |
| TC-CF-053 | CashFlowErrorModelApiTest#tc053 | 綠 |
| TC-CF-054 | CashFlowErrorModelApiTest#tc054 | 綠 |
| TC-CF-055 | CashFlowErrorModelApiTest#tc055 | 綠 |
| TC-CF-056 | CashFlowValidationApiTest#tc056 | 綠 |
| TC-CF-057 | CashFlowValidationApiTest#tc057 | 綠 |
| TC-CF-058 | CashFlowPeriodApiTest#tc058 | 綠 |
| TC-CF-059 | CashFlowCalculationApiTest#tc059 | 綠 |
| TC-CF-060 | CashFlowValidationApiTest#tc060 | 綠 |
| TC-CF-061 | CashFlowCalculationApiTest#tc061 | 綠 |
| TC-CF-062 | CashFlowPeriodApiTest#tc062 | 綠 |

## 2. 偏離設計之處與理由

1. **PeriodService 多兩個方法** `formByMonths`、`formByDueDates`（建表單；C3 責任欄寫「建表單」但簽名清單沒列）。依據：舊 `cashflow/src/main/java/org/mifos/platform/cashflow/ui/controller/CashFlowController.java:66-72,115-120`（先邊界、再展開、帶入旗標／loanAmount／indebtednessRatio）。
2. **沒有新增白名單以外的頂層類別。** `ErrorBodyFactory.ErrorItem/ErrorBody` 與 `CashFlowDtos` 內各 record 皆為巢狀型別。
3. **`application.yml` 多兩個基礎設定（非業務設定，`cashflow.max-months` 仍是唯一業務鍵）：**
   - `spring.web.resources.add-mappings=false`：否則對未註冊路徑 POST 會被靜態資源處理器回 405，而 C5 要求 404。`ApiExceptionHandler` 兜底對 `ErrorResponse` 類例外（404、405、415）保留原狀態，不轉成 500。
   - `spring.jpa.properties.hibernate.type.java_time_use_direct_jdbc=true`：不設時，Hibernate 以 `java.sql.Date`（JVM 預設時區的午夜）綁定 `LocalDate`，H2 連線沿用建立時的時區，TC-CF-051 在 Asia/Taipei 子案例讀回 2011-12-31。設定後直接以 `LocalDate` 綁定，與 JVM 時區無關（BR5.2）。
4. **負債比比較用 double 比較**（`calculated.doubleValue() >= allowed`），而非 C6 字面的 BigDecimal `compareTo`：允許比率型別為 Double，與舊 `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:91-93` 一致，結果相同。
5. **代碼→key 對照**：`cashflow_messages.properties` 已逐字複製自舊檔，key 與錯誤代碼完全相同（舊檔第 10-18 行，含 CUM 樣板 :13「Cumulative cash flow for {0} {1} should be greater than zero.」），`ErrorBodyFactory` 的對照表為恆等對照，沒有任何訊息退回 `defaultText`。訊息參數一律以字串代入（IND 為 `String.valueOf(double)`），避免 MessageFormat 把 1005.0 格式化成「1,005」。CUM 與 IND 的 message 在 TC-052 也做了句式斷言。
6. **測試範圍比 C9 寬**：TC-060 展開為 20 格（含「月份清單為 null」一列，C9 的 16 格全含）；TC-061 為 12 格；TC-054、TC-055 的子案例放在同一方法內（一 TC 一方法）；TC-055 另以 `/api/cashflow/capture`、`/cancel` 回 404 驗證沒有舊流程事件。
7. 測試讀回 TC-048 用 `CashFlowRepository`，其餘讀回用 `JdbcTemplate`；測試類別未新增白名單外的輔助類別，輔助方法在各測試類別內各自重複定義。
8. `.gitignore` 含 `!*.sql`、`!*.properties`、`!*.yml`；已用 `git status --short --ignored` 確認只有 `target/` 被忽略。

## 3. 可能有誤的 TC

目前沒有發現與原始碼矛盾的 TC，全部依 C9 原樣實作且為綠燈。僅供留意：

| TC-ID | 算式 | 依據 |
|---|---|---|
| TC-CF-034 | 經 OP4 無法達成（末月累計 55−76=−21 會出 CUM），故在 `CashFlowCalculatorTest` 以單元層測第⑤步，期望值 76／55 不變 | `cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowValidator.java:49-55,66-76` |
| TC-CF-033d | 1×100÷160=0.625，HALF_EVEN→0.62（與 TC-037a 還款能力 HALF_UP→0.63 並存，各依各自舊程式） | `CashFlowValidator.java:91-92`；`cashflow/src/main/java/org/mifos/platform/cashflow/ui/model/CashFlowForm.java:134-141` |

推論類 TC（OP5／OP7／OP8 清單缺席與 null，TC-061、TC-059b、TC-009、TC-011 等）舊行為 UNKNOWN，可由人工推翻。

## 4. 唯讀衝突的處理

沒有任何上游要求需要修改唯讀檔。所有檔案只新增在 `modernized/cashflow/` 之下；根 `pom.xml`、`cashflow/**` 及其他模組未動（以 `git status --short` 確認只有 `modernized/` 為新增）。
