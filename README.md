# Nova Visuals — Fabric 1.21.11

Тёмный glass-HUD, свой главный экран и ClickGUI. Только визуал, без боевых модулей.

## Сборка
Нужен JDK 21.
1. Добавь Gradle wrapper: скопируй `gradlew`, `gradlew.bat`, `gradle/wrapper/` из шаблона на https://fabricmc.net/develop
   (1.21.11) или выполни `gradle wrapper`, если Gradle установлен.
2. `./gradlew build` → `build/libs/nova-visuals-1.1.0.jar`.
3. Положи jar и Fabric API (0.139.5+1.21.11 или новее для 1.21.11) в `mods/`. Нужен Fabric Loader 0.18.x.

Версии в `gradle.properties` сверены с публичными источниками (Fabric docs / Maven / CurseForge):
Yarn `1.21.11+build.4`, Loader `0.18.4`, Loom `1.14-SNAPSHOT`, Fabric API `0.139.5+1.21.11`.

## Сборка без установки Gradle (через GitHub)
1. Создай пустой репозиторий на github.com и загрузи в него содержимое этой папки (Add file → Upload files).
2. Вкладка **Actions** → workflow **Build mod** → дождись зелёной галочки (~3-5 мин).
3. Открой запуск → **Artifacts** → скачай `nova-visuals-jar`. Файл `nova-visuals-1.1.0.jar` (без `-sources`) и есть мод.

## Управление
- **Right Shift** — открыть/закрыть ClickGUI (в мире и на главном экране). ESC тоже закрывает.
- ЛКМ по модулю — вкл/выкл, ПКМ или «+» — настройки, колесо — плавная прокрутка.
- Любой набор текста — поиск по названиям модулей, описаниям и названиям настроек.
- HUD-элементы таскаются мышью, пока открыт ClickGUI (привязка к сетке настраивается).
- Всё применяется сразу, без перезапуска. Сохраняется при закрытии GUI и выходе: `config/nova-visuals.json`.

## Модули и настройки
| Категория | Модули |
|---|---|
| Display | FPS, CPS, Speed, Coordinates, Direction, Server Info |
| Player | Armor, Effects, Item Info |
| Combat | Keystrokes, Target HUD |
| HUD | HUD Settings: привязка к сетке, размер сетки, тень текста, кнопка Reset HUD positions |
| Interface | Theme (акцент Primary/Secondary/Gradient, два цвета с пикером HSB, свечение Off/Low/High, прозрачность, скругление), Animations (вкл/выкл, скорость, тип easing, fade, slide, затемнение), Main Menu (фон Animated/Static/Gradient, число частиц) |

У каждого HUD-элемента есть переключатель «Background» и собственные опции (десятичные знаки, градусы компаса, время удержания Target HUD и т.д.).
Типы настроек в GUI: переключатель, слайдер, выпадающий список, цветовой пикер, кнопка.

## Анимации
Экспоненциальное сглаживание (frame-rate independent): появление/закрытие окна (fade + slide), fade-in/out HUD-элементов и их содержимого,
анимированные переключатели, hover кнопок, плавный скролл, переход цвета в Gradient-акценте, затемнение при открытии, появление главного меню из тьмы.
Все анимации отключаются одним переключателем «Animations»; для слабых ПК: Glow = Off/Low и Main Menu → Gradient.

## Архитектура
```
dev.nova.visuals
 ├─ NovaVisuals           точка входа, регистрация HUD (HudElementRegistry), тик, горячая клавиша
 ├─ Config                JSON-сохранение модулей, позиций и настроек
 ├─ module/               Module, Setting (BOOL/NUMBER/MODE/COLOR/BUTTON), Category, ModuleManager + служебные модули
 ├─ hud/                  HudModule (база), Hud (рендер-цикл), HudState (скорость, CPS), Elements (все элементы)
 ├─ ui/                   Theme (цвета, примитивы, easing, fade), ClickGuiScreen, CustomTitleScreen
 ├─ util/                 Input (GLFW), Edge (детектор фронта), Colors (HSB)
 └─ mixin/                MinecraftClientMixin (подмена TitleScreen)
```
Решения под 1.21.11: HUD через `HudElementRegistry` (старый `HudRenderCallback` не используется), масштаб текста через `Matrix3x2fStack`,
ввод в GUI опрашивается через GLFW (сигнатуры событий Screen менялись в 1.21.9+), без `java.awt`, без вызовов устаревших API.

## Ограничения
- Настоящего blur-стекла без шейдеров нет: эффект собран из полупрозрачных панелей, свечения и светлой кромки.
- Шрифт ванильный (свой TTF добавляется через font provider в ресурспаке).
- Проект не собирался в среде разработки (нет доступа к сети), готового jar нет. Если сборка укажет на несовпадение имён Yarn,
  правь точечно: `NovaVisuals` (HUD-регистрация), `hud/Elements` (`getCurrentFps`, `getCurrentServerEntry`, `getPlayerList`, `targetedEntity`).
