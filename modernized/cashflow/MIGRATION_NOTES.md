# MIGRATION_NOTES

驗證指令：`mvn -B -o -fae test`（在 `modernized/cashflow/`）→ 99 個測試，失敗 0、錯誤 0、跳過 0，BUILD SUCCESS。沒有 `@Disabled`、assume 或 skipTests。

## 1. TC 對照

| TC-ID | 測試類別#方法 | 結果 |
|---|---|---|
| TC-CF-001 | CashFlowApiTest#tc001 | 綠 |
| TC-CF-002 | CashFlowApiTest#tc002 | 綠 |
| TC-CF-003 | CashFlowApiTest#tc003 | 綠 |
| TC-CF-004 | CashFlowApiTest#tc004 | 綠 |
| TC-CF-005 | CashFlowApiTest#tc005 | 綠 |
| TC-CF-006 | CashFlowApiTest#tc006 | 綠 |
| TC-CF-007 | CashFlowApiTest#tc007 | 綠 |
| TC-CF-008 | CashFlowApiTest#tc008 | 綠 |
| TC-CF-009 | CashFlowApiTest#tc009 | 綠 |
| TC-CF-010 | CashFlowApiTest#tc010 | 綠 |
| TC-CF-011 | CashFlowApiTest#tc011 | 綠 |
| TC-CF-012 | CashFlowApiTest#tc012 | 綠 |
| TC-CF-013 | CashFlowApiTest#tc013 | 綠 |
| TC-CF-014 | CashFlowApiTest#tc014 | 綠 |
| TC-CF-015 | ValidateApiTest#tc015 | 綠 |
| TC-CF-016 | CashFlowApiTest#tc016 | 綠 |
| TC-CF-017 | CashFlowApiTest#tc017 | 綠 |
| TC-CF-018 | CashFlowApiTest#tc018 | 綠 |
| TC-CF-019 | CashFlowApiTest#tc019 | 綠 |
| TC-CF-020 | CashFlowApiTest#tc020 | 綠 |
| TC-CF-021 | CashFlowApiTest#tc021 | 綠 |
| TC-CF-022 | CashFlowApiTest#tc022 | 綠 |
| TC-CF-023 | CashFlowApiTest#tc023 | 綠 |
| TC-CF-024 | ValidateApiTest#tc024 | 綠 |
| TC-CF-025 | ValidateApiTest#tc025 | 綠 |
| TC-CF-026 | ValidateApiTest#tc026 | 綠 |
| TC-CF-027 | ValidateApiTest#tc027 | 綠 |
| TC-CF-028 | ValidateApiTest#tc028 | 綠 |
| TC-CF-029 | ValidateApiTest#tc029 | 綠 |
| TC-CF-030 | ValidateApiTest#tc030 | 綠 |
| TC-CF-031 | ValidateApiMessageTest#tc031 | 綠 |
| TC-CF-032 | ValidateApiTest#tc032 | 綠 |
| TC-CF-033 | ValidateApiTest#tc033 | 綠 |
| TC-CF-034 | ValidateApiTest#tc034 | 綠 |
| TC-CF-035 | ValidateApiTest#tc035 | 綠 |
| TC-CF-036 | ValidateApiTest#tc036 | 綠 |
| TC-CF-037 | ValidateApiTest#tc037 | 綠 |
| TC-CF-038 | ValidateApiTest#tc038 | 綠 |
| TC-CF-039 | ValidateApiTest#tc039 | 綠 |
| TC-CF-040 | ValidateApiTest#tc040 | 綠 |
| TC-CF-041 | ValidateApiTest#tc041 | 綠 |
| TC-CF-042 | ValidateApiTest#tc042 | 綠 |
| TC-CF-043 | ValidateApiTest#tc043 | 綠 |
| TC-CF-044 | ValidateApiTest#tc044 | 綠 |
| TC-CF-045 | ValidateApiTest#tc045 | 綠 |
| TC-CF-046 | ValidateApiTest#tc046 | 綠 |
| TC-CF-047 | ValidateApiTest#tc047 | 綠 |
| TC-CF-048 | ValidateApiTest#tc048 | 綠 |
| TC-CF-049 | ValidateApiTest#tc049 | 綠 |
| TC-CF-050 | ValidateApiTest#tc050 | 綠 |
| TC-CF-051 | ValidateApiTest#tc051 | 綠 |
| TC-CF-052 | ValidateApiTest#tc052 | 綠 |
| TC-CF-053 | CashFlowApiTest#tc053 | 綠 |
| TC-CF-054 | CashFlowApiTest#tc054 | 綠 |
| TC-CF-055 | CashFlowApiTest#tc055 | 綠 |
| TC-CF-056 | CashFlowApiTest#tc056 | 綠 |
| TC-CF-057 | CashFlowApiTest#tc057 | 綠 |
| TC-CF-058 | CashFlowApiTest#tc058 | 綠 |
| TC-CF-059 | CashFlowApiTest#tc059 | 綠 |
| TC-CF-060 | CashFlowApiTest#tc060 | 綠 |
| TC-CF-061 | CashFlowApiTest#tc061 | 綠 |
| TC-CF-062 | StoredCashFlowApiTest#tc062 | 綠 |
| TC-CF-063 | StoredCashFlowApiTest#tc063 | 綠 |
| TC-CF-064 | StoredCashFlowApiTest#tc064 | 綠 |
| TC-CF-065 | StoredCashFlowApiTest#tc065 | 綠 |
| TC-CF-066 | StoredCashFlowApiTest#tc066 | 綠 |
| TC-CF-067 | ValidateApiMessageTest#tc067 | 綠 |
| TC-CF-068 | ValidateApiMessageTest#tc068 | 綠 |
| TC-CF-069 | ValidateApiMessageTest#tc069 | 綠 |
| TC-CF-070 | ValidateApiMessageTest#tc070 | 綠 |
| TC-CF-071 | ValidateApiMessageTest#tc071 | 綠 |
| TC-CF-072 | ValidateApiMessageTest#tc072 | 綠 |
| TC-CF-073 | ValidateApiMessageTest#tc073 | 綠 |
| TC-CF-074 | CashFlowApiBadRequestTest#tc074 | 綠 |
| TC-CF-075 | CashFlowApiBadRequestTest#tc075 | 綠 |
| TC-CF-076 | CashFlowApiBadRequestTest#tc076 | 綠 |
| TC-CF-077 | CashFlowApiBadRequestTest#tc077 | 綠 |
| TC-CF-078 | CashFlowApiBadRequestTest#tc078 | 綠 |
| TC-CF-079 | CashFlowApiBadRequestTest#tc079 | 綠 |
| TC-CF-080 | CashFlowApiBadRequestTest#tc080 | 綠 |
| TC-CF-081 | CashFlowApiBadRequestTest#tc081 | 綠 |
| TC-CF-082 | CashFlowApiBadRequestTest#tc082 | 綠 |
| TC-CF-083 | CashFlowApiBadRequestTest#tc083 | 綠 |
| TC-CF-084 | StoredCashFlowApiTest#tc084 | 綠 |
| TC-CF-085 | StoredCashFlowApiTest#tc085 | 綠 |
| TC-CF-086 | StoredCashFlowApiTest#tc086 | 綠 |
| TC-CF-087 | StoredCashFlowApiTest#tc087 | 綠 |
| TC-CF-088 | ValidateApiMessageTest#tc088 | 綠 |
| TC-CF-089 | ValidateApiMessageTest#tc089 | 綠 |
| TC-CF-090 | CashFlowApiTest#tc090 | 綠 |
| TC-CF-091 | CashFlowApiBadRequestTest#tc091 | 綠 |
| TC-CF-092 | CashFlowApiBadRequestTest#tc092 | 綠 |
| TC-CF-093 | ApiErrorHandlingWebTest#tc093 | 綠 |
| TC-CF-094 | ApiErrorHandlingWebTest#tc094 | 綠 |
| TC-CF-095 | CashFlowPersistenceTest#tc095 | 綠 |
| TC-CF-096 | ValidateApiMessageTest#tc096 | 綠 |
| TC-CF-097 | CashFlowPropertiesTest#tc097 | 綠 |
| TC-CF-098 | BuildConstraintsTest#tc098 | 綠 |
| TC-CF-099 | StoredCashFlowApiTest#tc099 | 綠 |

## 2. 偏離設計之處與理由

1. **測試類別拆分與輔助類別**：附錄 C3 的 CAT 拆成 `CashFlowApiTest`（001–023、053–061、090）與 `CashFlowApiBadRequestTest`（074–083、091、092）；VAT 拆成 `ValidateApiTest` 與 `ValidateApiMessageTest`（067–073、088、089、096）。原因是單檔不得超過 400 行。另新增測試輔助類別 `api.ApiTestBase`（只含 JSON 組字串與讀取輔助方法，沒有斷言、沒有測試）。這幾個類別不在 C3 白名單。
2. **新增 TC-CF-099**（`StoredCashFlowApiTest#tc099`）：依階段 5 的核准備註 ①，`POST /cashflows` 的 notes 超過 300 字回 400（`CashFlowStorageService` 丟 `InvalidRequestException`）；300 字回 201。這是 C9 沒有的補充測試，因此測試數為 99。
3. **maxMonths ≤ 0 啟動失敗**（核准備註 ⑤）：`CashFlowProperties` 加 `@Validated`＋`@Min(1)`，`CashFlowApplication` 加 `@ConfigurationPropertiesScan`（附錄 C3 沒寫，但屬同一類別的行為）。
4. **TC 輸入自行補定**：stage 4 的 stories 在 TC-CF-050 之後被截斷，我只有 C9 的期望值，沒有 Given/When。下列 TC 的輸入是我依 C9 期望值反推、自行決定的，期望值沒有改：050（5月 r50/e20、6月 r30/e26、7月 r20/e30）、051、052、053（1000、500、4395、300）、054（60、10、50、3200 → 3.125 HALF_UP=3.13）、055、056–061（共用範例：5月 r100/e10、6月 r50/e0、7月 r0/e0，capital 123、liability 456，貸款額 1000，撥款日 2012-06-15；TC-060 撥款日 2012-05-10）、062–066、067–069、074–086（各 400 案例的具體輸入）、087、090–092。待確認 TC（014、018、029、062、087）以 C9／stories 暫定輸入寫成可執行並通過；018 的暫定輸入為 2012-05（r10/e5/notes "first"）與 2012-06（r20/e8）。
5. **TC-CF-061**：C9 只寫「200，cumulative 仍 90、140、140」。我實作為先呼叫 monthly-details，再用同一份輸入呼叫 transform，確認未調整值不變（不寫回，CTRL:75-113 沒有改動 form）。
6. **TC-CF-068**：依 C9 取 TC-CF-031 的亂序輸入觸發累計訊息，再用另外三次 validate 呼叫觸發其他代碼，九條訊息文字都寫死在測試裡。
7. **TC-CF-065**：`CASH_FLOW_ID` 的 NOT NULL 由 `@JoinColumn(nullable=false)` 產生，以 H2 `information_schema.columns` 比對，名稱用 `equalsIgnoreCase`。
8. **cashFlow.http.500 訊息**：properties 寫成 `Internal server error.`（含句點），以符合 TC-CF-093 的期望字串；C6 清單沒有句點。其他 http 訊息同樣補句點。
9. **BigDecimal 預設 scale（O9）**：欄位用 JPA 預設（Hibernate 預設 scale 2），測試以 `compareTo`／`doubleValue` 比對。與舊 hbm 沒有 precision／scale（`cashflow/src/main/resources/org/mifos/platform/cashflow/domain/CashFlow.hbm.xml:14-15`）的差異屬 C4 已列。
10. **舊行為依據**（均已對照原始碼）：驗證順序與短路 `CashFlowValidator.java:36-47,49-55,66-76`；負債比 `CashFlowValidator.java:85-99`、觸發條件 `CashFlowForm.java:101-104`、`CashFlowDetail.java:79-81`；還款能力 `CashFlowForm.java:138-141`；邊界 `CashFlowServiceImpl.java:67-74`；月份產生 `CashFlowServiceImpl.java:52-64`；撥款月調整 `CashFlowController.java:75-113`；儲存只在有月份時寫資本負債 `CashFlowServiceImpl.java:76-84`。
11. **檢查項**：Boot 4 類別皆以編譯確認可用（`SpringBootTest` 在 `org.springframework.boot.test.context`，`JsonMapperBuilderCustomizer` 在 `org.springframework.boot.jackson.autoconfigure`，`StreamWriteFeature.WRITE_BIGDECIMAL_AS_PLAIN` 在 `tools.jackson.core`），不需走退路；C8 的 `@SpringBootTest` 端到端方案全部可行，SAT 不需退路。
12. **Double 欄位**：`loanAmount`、`indebtednessRatio` 以 `Double` 接收，轉 BigDecimal 一律 `BigDecimal.valueOf`；`monthsFor` 的月數以 `Math.ceil` 比較上限，月份逐月產生（對照 `CashFlowServiceImpl.java:55` 的 `i < numberOfMonths`）。

## 3. 可能有誤的 TC

沒有發現期望值與舊原始碼矛盾的 TC。以下僅為提醒（均未改測試）：

| TC-ID | 算式 | 依據 |
|---|---|---|
| TC-CF-049 | 100÷32＝3.125，HALF_EVEN→3.12，args 為 [3.12, 3.0]；與 TC-CF-054 的 HALF_UP（3.125→3.13）是刻意不同的兩種捨入 | `CashFlowValidator.java:91-92`、`CashFlowForm.java:139-140` |
| TC-CF-050 | 舊測試 V9 的 76／55 在真實驗證下不成立（stories 衝突 X1），改用累計為正的輸入，合計 100／76 | `CashFlowValidator.java:66-76` |

## 4. 唯讀衝突的處理

本次沒有任何需要修改唯讀檔的情形。所有變更都是 `modernized/cashflow/` 底下的新增檔案；根 `pom.xml`、`cashflow/**` 與其他模組一個字都沒動，新專案不掛進根 pom 的 `<modules>`，也不依賴任何 `org.mifos` 模組。
