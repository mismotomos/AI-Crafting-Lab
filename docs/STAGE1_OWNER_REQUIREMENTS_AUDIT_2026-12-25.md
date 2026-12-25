# Полный аудит требований владельца к Stage 1 — 2026-12-25

## Итог

**Stage 1 НЕ ЗАВЕРШЁН. Общая оценка всего списка: около 50%.**

Это взвешенная оценка требований целиком, а не доля написанного кода. Основания некоторых систем уже реализованы и автоматические сборки проходят, но отсутствуют несколько крупных обязательных частей: реальные modded staff/wand mechanics, миллионный корпус примеров и обучение, варианты одного концепта, широкое фактическое применение состояния ингредиентов, игровая приёмка и полная parity-проверка оригинала.

## Подтверждение текущей ветки и CI

- Реализационная ветка: chief/restart-2.0.0-from-original.
- PR #14: открыт, Draft, base main. Не объединять.
- main не изменялся в рамках этой работы.
- Текущий PR head: 079cbcb486dc53e52233e78f7785f685fb0be62c.
- Package H exact-head CI: Push 51747327698 PASS; PR 51747330385 PASS.
- Package I exact-head CI: Push 51753899833 PASS; PR 51753902677 PASS.
- Package J exact-head CI: Push 51756084181 PASS; PR 51756091214 PASS.
- Package K runs 51758492740 и 51758497981 на промежуточном SHA были CANCELLED, не считать отдельным полным exact-head CI PASS.
- Package L exact-head CI: Push 51761745115 PASS; PR 51761749600 PASS.
- Package M первые сборки 51766087108 и 51766092873 были FAIL не из-за production-компиляции, а из-за устаревшего source-contract теста кисточки: код начал проверять BrushItem на точном output, а тест всё ещё требовал жёсткий adapter ID aicraft:brush.
- Проверка исправлена в VerificationSuite: ожидание теперь соответствует реальному контракту — выход должен быть экземпляром BrushItem.
- После исправления: Push Build 51766864913 PASS; PR Build 51766869078 PASS на текущем PR head 079cbcb486dc53e52233e78f7785f685fb0be62c.
- Эти PASS доказывают компиляцию и автоматическую VerificationSuite, но НЕ доказывают запуск команды selftest в Minecraft, реальное поведение кисточки или сетевые/многопользовательские сценарии.

## Полный статус списка владельца

| Требование | Статус | Что реализовано и что остаётся |
|---|---|---|
| Сохранить идею и фундамент оригинального AICraftingTable 2.0.0; не переписывать весь мод без причины | ЧАСТИЧНО | Рестарт строится на оригинальном 2.0.0, сохраняет основной crafting-table flow и добавляет целевые системы. Оригинальный JAR используется как неизменяемый parity reference. Полная проверка каждого из 183 классов, 63 assets и 28 data resources ещё не закрыта. |
| Обычный крафт должен создавать новый предмет, а не выдавать исходный шаблон | В ОСНОВНОМ РЕАЛИЗОВАНО | Обычная генерация создаёт свежий AICraft output, а выбранный vanilla/mod item является template/evidence. Единственное явное исключение старого flow — специальная modifier book меняет существующий AICraft target, сохраняя его identity. |
| Собрать все шаблоны vanilla и загруженных модов | ОСНОВА РЕАЛИЗОВАНА | Runtime catalogue автоматически индексирует зарегистрированные Item и Block из текущих загруженных registry: registry ID, mod owner, class/hierarchy, часть tags/components/attributes/block properties и evidence. Не индексируются private/unregistered helper classes внутри произвольных JAR. Это нельзя обещать без API/интеграции мода. |
| AI должен уметь находить шаблоны по всему каталогу | ЧАСТИЧНО | Есть полный локальный индекс, поиск и bounded pagination. AI может просить до трёх дополнительных страниц по 20 записей (offset 0/20/40). Весь каталог не передаётся в один prompt; initial prompt использует ограниченный ranked subset, затем AI может сделать ограниченные запросы страниц. |
| Поддержка лопат, кирок, топоров, мотыг, брони, кисточек, посохов/жезлов, еды, блоков и обычных предметов | ЧАСТИЧНО | Есть отдельные native patterns для кирки/топора/лопаты/мотыги, четыре armor pieces, brush, food/block/basic outputs. Staff/rod/wand распознаются в поисковых синонимах и class hierarchy, но полные patterns и настоящие per-mod output/mechanic adapters для них отсутствуют. |
| Использовать реальные классы как источник поведения, но генерировать свой AICraft output | ЧАСТИЧНО / СИЛЬНЫЙ ФУНДАМЕНТ | Встроенные outputs: MainItem, MainFoodItem, MainBrushItem, четыре AICraftArmorItem и block foundation. Добавлены TrustedItemTemplateOutputAdapter и AICraftGeneratedOutput для внешних интеграций. Выход адаптера должен быть новым Item, реализующим AICraftGeneratedOutput; произвольный новый vanilla/mod Item отклоняется. Но конкретных интеграций всех модов ещё нет. |
| Создать много классов для новых уникальных механик | ЧАСТИЧНО | Создана безопасная extension API для скомпилированных output adapters и mechanic inspectors. Это не готовая библиотека десятков/сотен уникальных механик. Новые механики должны добавляться только при наличии реального исполнения и тестов; пустые placeholder classes не считать готовой реализацией. |
| Распознавать формы инструментов и брони, а не считать всё инструментом | ЧАСТИЧНО | Раздельные patterns: Pickaxe, две формы Axe, Shovel, две формы Hoe, Helmet, Chestplate, Leggings, Boots, Brush. Проверяются форма/реальные стеки и соответствие концепту результата. Pickaxe различает три материала головы в слотах 0/1/2 и рукоять в слотах 4/7. Brush: bristle slot 1, core slot 4, handle slot 7. Нужны более широкие positive/negative fixtures, особенно для модовых материалов, ложных форм и staff/wand. |
| Кисточка должна быть настоящей функциональной кисточкой | РЕАЛИЗОВАНО В ИСХОДНИКАХ; CI PASS | MainBrushItem наследуется от Minecraft BrushItem. Recipe pattern, роли слотов, prompt и validator поддерживают archaeology brushing. Выход — свежий AICraft BrushItem, не vanilla Items.BRUSH. Exact-output mechanics проверяются на самом новом стеке. Package M test assertion был исправлен, после чего Push и PR Build прошли. Реальное очищение archaeology blocks в игре всё ещё NOT TESTED. |
| Учитывать контекст крафта и порядок всех ингредиентов | ЧАСТИЧНО / СИЛЬНЫЙ ФУНДАМЕНТ | AI получает девять позиций row-major, exact registry IDs/classes/counts, damage/durability, energy, active/stored enchantments, attributes, CustomData и semantic roles известных patterns. Recipe snapshot v2 сохраняет девять позиций и роли. Не все пользовательские patterns и semantic roles покрыты; полной гарантии понимания любого намерения ещё нет. |
| Название должно соответствовать задуманному предмету | ЧАСТИЧНО | Имя генерируется и сохраняется в AICraft metadata/CUSTOM_NAME; MainItem, Brush и Armor применяют общий красный статус для неработающей запрошенной механики. Нет универсального семантического валидатора, доказывающего, что любое название соответствует реально выполняемому назначению. |
| Красное имя при отсутствующей механике; зелёный только если всё работает | ЧАСТИЧНО | Есть VERIFIED/MISSING/UNKNOWN, причины/tooltip/Lore, cumulative AND на одном output и красное имя для MainItem/food-наследника/brush/armor. UNKNOWN не должен становиться GREEN. Trusted inspector проверяет exact generated output отдельно от source template; конфликт VERIFIED/MISSING превращается в UNKNOWN. Однако универсальные механики и все block/special-item cases не покрыты. |
| Бирюзовая/особая книга не должна быть пустышкой | СТРОГИЙ GATE РЕАЛИЗОВАН | По имени/цвету книга не распознаётся. Нужна точная регистрация в специальном item tag/registry и допустимая пара special-book + existing AICraft target recipe. Иначе назначение MISSING. Старый flow open/seal/preserve должен сохранять существующую identity/texture. Runtime testing ещё требуется. |
| Заряженная батарея должна переносить заряд и ёмкость | ЧАСТИЧНО | Есть per-stack NeoForge EnergyStorage в AICraft CustomData, charge/capacity/receive/extract, copy behavior. Источник выбирается по exact template ingredient или единственному unambiguous energy ingredient; несколько источников дают UNKNOWN. Отдельно различаются charge и capacity: template probe может показать capacity, но не притворяется перенесённым charge. Foreign energy APIs не универсализированы. Нет live save/reload/reconnect/client sync/multiplayer доказательств. |
| Зачарованная кирка должна сохранять подходящие зачарования | ЧАСТИЧНО | Совместимые active enchantments переносятся в новый результат; per-enchantment outcomes фиксируют фактическое применение. Несовместимые остаются provenance. Stored enchantments в обычном крафте не превращаются в active автоматически; enchanted-book modifier path обрабатывается отдельно. Отдельный live test enchanted pickaxe + save/reload/sync не выполнен. |
| Переносить durability, attributes, components, CustomData, fluid/container и прочее | ЧАСТИЧНО | Есть durability ratio transfer, armor attributes/durability и точечные dye/trim/repair/enchantment paths. Generic arbitrary CustomData и generic attributes во многих случаях сохраняются provenance-only, не применяются к иному Item class. Не все components, fluid/container state и mod-specific fields operationally transferred. Для этого требуются совместимые адаптеры. |
| Ясно записывать результат каждого переноса | ЧАСТИЧНО РЕАЛИЗОВАНО | Есть ledger APPLIED/PRESERVED_NOT_APPLIED/MISSING/UNKNOWN с field, source slot, registry ID, source/output summaries, reason, adapter ID; limit 128 и explicit truncation. Package K exact-head runs ранее CANCELLED; код позже входил в более поздние прошедшие L/M builds, но нужно отдельно проверить полную runtime матрицу каждого transfer field. |
| Сохранять данные всех девяти ингредиентов | ЧАСТИЧНО | Recipe snapshot v2 фиксирует EMPTY/PRESENT, positions, IDs/classes/counts/durability, roles, active/stored enchantments, attribute summary, bounded component summary и bounded CustomData; oversized snapshots помечаются PARTIAL. Не хватает полной информации о provider/model/quality budget, training dataset refs, variation IDs/seeds, texture hash и runtime persistence/sync verification. |
| 16×16 по умолчанию; 24×24/32×32 только при оправдании | РЕАЛИЗОВАНО В КОДЕ И CI | Visual Architect defaults to 16; 24/32 допускаются при rationale; выбранный размер и причина проходят через image/pixelization/texture fallback и хранятся. Package H Push/PR PASS. Renderer/reload/network live tests остаются. |
| Текстура должна гармонировать с ингредиентами и выглядеть как Minecraft pixel art | ЧАСТИЧНО | Prompt и visual context указывают использовать материалы/палитру/форму ингредиентов и сохранять pixel-art стиль. Но это guidance, а не реальное обучение на полном craft corpus. Визуальная оценка в игре не проведена. |
| Обучить AI на миллионах крафтов | НЕ РЕАЛИЗОВАНО | Нет подтверждённого dataset на миллионы примеров, retrieval database, training run, версии обученной модели и evaluation. Registry search и prompt examples не являются обучением. |
| При повторном крафте того же концепта предлагать варианты этого же предмета | НЕ РЕАЛИЗОВАНО | Нет постоянного concept ID, variation ID/seed, similarity-based grouping, selector вариантов или истории связи дизайнов. |
| Полные debug-команды | ЧАСТИЧНО | Permission level 2. Уже есть held, provenance, specialbook, grid, registry, implementation, descriptors, adapters, catalogrefresh, catalogsearch, stackmechanic, selftest, energytest, audit, resourceaudit, placedblock, blockselftest, blocktextures, blockheld, concept. Нет полного model/profile/quality/budget trace, variation debug, полного texture hash/sync, network/reconnect/persistence report и parity audit по каждому элементу. |
| Только один этап разработки — во время крафта проектируется база предмета | СОБЛЮДАЕТСЯ | Активная работа относится к Stage 1: новый базовый предмет/блок, функциональность, совместимое состояние, первоначальная текстура и provenance. Stage 2/3 не включаются в текущую генерацию и не объявляются завершёнными. |
| Каждое изменение/идея записываются для AI swarm | В ОСНОВНОМ СОБЛЮДАЕТСЯ | Обновляются owner memory, engineering notebook, Stage 1 checklist, handoff, continuity, implementation BRANCH_STATUS и Control Room Issue #5. Этот аудит также должен быть сохранён во всех канонических местах. |

## Что именно есть по пакетам

- H — adaptive visual texture resolution: 16/24/32 pipeline, rationale и compatibility. Push+PR PASS.
- I — armor output adapter: четыре slot-specific AICraft armor outputs, exact slot validation, properties/durability и resources. Push+PR PASS.
- J — recipe provenance v2: nine-slot snapshots, roles, enchantments, attributes, component/CustomData summaries, energy source summaries и debug provenance. Push+PR PASS.
- K — transfer outcome ledger: statuses/source/value/reason/adapter; conservative source selection. Отдельные exact-head runs на промежуточном SHA CANCELLED; код находится в ветке и позднее компилировался в L/M.
- L — full local registry indexing + bounded AI pagination/search, semantic nine-slot context, stricter DiggerItem patterns, special-book gating, brush pattern. Push+PR PASS.
- M — trusted compiled template-output + exact-output mechanic adapter API, AICraftGeneratedOutput identity contract, stale metadata cleanup, shared red status for brush/armor, debug full-output test. Initial CI failed because of stale Brush source assertion; fixed. Latest Push 51766864913 and PR 51766869078 PASS.

## Чего нельзя считать доказательством

1. Успешная компиляция и source-contract tests не означают, что selftest запускался в Minecraft.
2. Полный локальный registry index не означает, что весь каталог одновременно отправлен AI.
3. Обнаружение staff class не означает, что модовая способность работает на новом AICraft output.
4. Сохранение данных в provenance не означает operational transfer.
5. Код EnergyStorage не доказывает save/reload, reconnect и network sync без runtime тестов.
6. Успешный CI не означает полную parity с оригинальным 2.0.0.
7. Интерфейсы для интеграций не означают, что все моды уже интегрированы.

## Главные оставшиеся блокеры Stage 1

1. Выполнить /aicraft debug selftest в запущенном Minecraft 1.21.1 NeoForge и сохранить результаты по каждому пункту.
2. Проверить кисточку на archaeology blocks, броню (equip/render/repair/dye/trim), шаблоны инструментов, enchanted pickaxe, charged battery.
3. Проверить перенос состояния на реальных ItemStacks через save/reload, reconnect, client/server sync, dedicated server и multiplayer.
4. Реализовать реальные per-mod trusted adapters для конкретных посохов/жезлов/жезловых механик после изучения их реальных API. Никаких фальшивых placeholder capabilities.
5. Расширить semantic validation названия/намерения и positive/negative fixtures всех supported patterns.
6. Довести operational transfer для совместимых components, attributes, CustomData, fluid/container и foreign energy APIs. Не выдавать provenance-only за applied.
7. Создать traceable craft-example corpus/retrieval pipeline; отдельно — training/evaluation pipeline. Million-example target пока открыт.
8. Реализовать persistent same-concept IDs, variation IDs/seeds и repeat-craft choices.
9. Довести полный debug trace model/profile/quality/budget/texture/variation/network/persistence.
10. Закрыть полную parity matrix с оригинальным 2.0.0 и client/dedicated-server/modpack acceptance.
11. Получить явное acceptance владельца. До этого Stage 1 не завершён и финальную gameplay-test сборку не выдавать.

## Оценка

**~50% общего списка**. Ранее озвученные 57% оказались завышены: они недостаточно учитывали отсутствующие million-example data/training, variation system, реальные per-mod mechanic implementations, generic operational transfer, original parity и live runtime acceptance. Сейчас Package M CI после исправления устаревшего Brush test PASS, но это не делает Stage 1 завершённым.

Следующий безопасный шаг: продолжать точечно закрывать runtime/transfer/pattern gaps после того, как все последние CI проверки PASS; не переписывать исходную архитектуру без доказанной причины; PR #14 остаётся Draft, main untouched.
