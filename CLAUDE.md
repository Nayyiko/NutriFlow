# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

NutriFlow (膳流智控) is an Android application built with Jetpack Compose for smart kitchen management, recipe discovery, and reducing food waste through AI-powered features.

## Build Commands

### Building the project
```bash
# On Windows
gradlew.bat build

# On Linux/macOS
./gradlew build
```

### Running the app
```bash
# Install debug build to connected device/emulator
gradlew.bat installDebug

# Or use Android Studio's Run configuration
```

### Running tests
```bash
# Unit tests
gradlew.bat test

# Instrumented tests (requires connected device/emulator)
gradlew.bat connectedAndroidTest

# Run a specific test class
gradlew.bat test --tests com.example.nutriflow.ExampleUnitTest
```

### Code quality
```bash
# Clean build artifacts
gradlew.bat clean

# Build with lint checks
gradlew.bat app:lint
```

## Architecture

### Tech Stack
- **UI Framework**: Jetpack Compose with Material3
- **Navigation**: Jetpack Navigation Compose
- **Architecture**: MVVM with ViewModels and StateFlow
- **Networking**: Retrofit2 + OkHttp
- **Backend-as-a-Service**: Bmob (Chinese BaaS) for user auth and data storage
- **AI Integration**: Qwen (通义千问) API for food recognition and recipe recommendations
- **Image Loading**: Coil
- **Camera**: CameraX
- **Local Persistence**: DataStore Preferences for session management
- **Image Cropping**: uCrop
- **Language**: Kotlin 2.0.21, target SDK 35 (min SDK 26)

### Package Structure
```
com.example.nutriflow/
├── MainActivity.kt              # Entry point with Scaffold + bottom nav
├── NutriFlowApplication.kt      # Application class, initializes Bmob SDK
├── navigation/
│   ├── Screen.kt                # Sealed class defining all routes
│   ├── NavHost.kt              # Navigation graph with composable destinations
│   └── BottomNavBar.kt         # Bottom navigation bar component
├── data/
│   ├── model/                  # Data models (User, Recipe, FoodItem, etc.)
│   ├── local/                  # Local storage (SessionManager with DataStore)
│   └── repository/
│       ├── BmobRepository.kt   # Backend operations (auth, food items, recipes, etc.)
│       └── QwenRepository.kt   # AI operations (food recognition, recommendations)
├── ui/
│   ├── screens/                # Composable screen implementations
│   ├── viewmodel/              # ViewModels for each screen/feature
│   ├── components/             # Reusable UI components
│   └── theme/                  # App theming (colors, typography)
└── network/
    ├── BmobModels.kt           # Bmob SDK data models
    ├── QwenClient.kt           # Retrofit client for Qwen API
    └── BaiduAiHelper.kt        # Legacy Baidu AI helper (may be unused)
```

### Key Architecture Patterns

**State Management**: ViewModels expose StateFlow/MutableStateFlow that UI observes via `collectAsState()`.

**Authentication Flow**: AuthViewModel manages login state using a `sealed class AuthState`. Session persistence is handled by SessionManager (DataStore). On app start, auth status is checked and user is redirected to Login if unauthenticated.

**Navigation**: Single-activity architecture with Jetpack Navigation. Routes defined in `Screen.kt` sealed class. Bottom nav appears only on main tabs (Home, Recipes, Scan, ShoppingList, Profile).

**Repository Pattern**:
- `BmobRepository` wraps Bmob SDK calls (auth, CRUD operations for food items, recipes, shopping list, etc.)
- `QwenRepository` wraps Qwen AI API calls for vision and text generation

**Data Models**:
- Domain models in `data/model/` (e.g., `User`, `Recipe`, `FoodItem`)
- Bmob-specific models in `network/BmobModels.kt` (e.g., `BmobFoodItem`, `AppUser`)
- Extension functions convert between domain and Bmob models (e.g., `BmobFoodItem.toFoodItem()`)

### Backend Integration (Bmob)

Bmob is used for:
- User authentication (username/password)
- Data storage: Food items, recipes, shopping list items, cooking history
- File storage: User avatar uploads

API credentials are stored in `app/build.gradle.kts` as BuildConfig fields:
- `BMOB_APP_ID`
- `BMOB_REST_API_KEY`
- `QWEN_API_KEY`

**Important**: When modifying Bmob-related code, ensure proper error handling with `Result<T>` return types from repository suspend functions.

### AI Features (Qwen)

Used for:
1. **Food Recognition** (`qwen-vl-plus` model): Identifies ingredients from camera photos
2. **Recipe Recommendations** (`qwen-plus` model): Suggests recipes based on available ingredients
3. **Chat Assistant** (`qwen-turbo` model): General cooking/kitchen assistance

All AI calls return structured JSON that is parsed into data classes in `QwenRepository.kt`.

### Screen Flow

1. **Login** → User enters credentials → AuthViewModel calls `BmobRepository.login()`
2. **Home (ChefDashboard)** → Main hub with quick actions to Pantry, Scan, Recipe Matching
3. **Scan (AiVisionScanner)** → Camera capture → Qwen identifies food → Add to Pantry
4. **Pantry (SmartPantry)** → View/manage food inventory with expiry tracking
5. **Recipe Matching** → AI suggests recipes based on pantry contents
6. **Profile** → User settings, dietary preferences, achievements, nutrition report, cooking history

### Shared ViewModels

The `PantryViewModel` is instantiated at the NavHost level and shared between `AiVisionScannerScreen` and `SmartPantryScreen` to ensure that items added via the scanner immediately appear in the pantry view.

## Development Notes

### Adding a New Screen

1. Create screen Composable in `ui/screens/`
2. Add route to `navigation/Screen.kt` sealed class
3. Add composable destination to `navigation/NavHost.kt`
4. Create ViewModel in `ui/viewmodel/` if state management needed
5. Update bottom nav bar in `MainActivity.kt` if it's a main tab

### Adding a New Data Model

1. Create domain model in `data/model/`
2. Create corresponding Bmob model in `network/BmobModels.kt` if persisting to backend
3. Add conversion extension functions (`.toDomainModel()`, `.toBmobModel()`)
4. Add repository methods in `BmobRepository.kt`

### API Keys

The app includes API keys in `app/build.gradle.kts`. When contributing, ensure sensitive keys are not committed. Consider using local.properties for local development overrides.

### UI Components

Common reusable components are in `ui/components/`:
- `RecipeCard.kt`: Recipe display card
- `FoodItemCard.kt`: Food item display card
- `CommonComponents.kt`: Loading indicators, error messages, etc.
- `BottomNavBar.kt`: Bottom navigation bar

必须用中文回复我
