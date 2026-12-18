# TamisKnits – project rules

Android app (Kotlin, Jetpack Compose, Firebase Auth + Firestore, Hilt). Three roles: client, admin,
delivery driver (UserTypeIds).

## Firebase plan

Free Spark plan: NO Cloud Functions, NO Firebase Storage. Everything is done from the app +
firestore.rules. Don't touch functions/.

## Architecture (follow exactly)

- Each screen: XxxPage.kt + XxxViewModel.kt (@HiltViewModel, MutableStateFlow/StateFlow) +
  XxxUiState.kt + XxxUseCase.kt (@Inject constructor). See features/client/ and features/delivery/
  for examples.
- Shared repositories live in repository/ (OrderRepository, ProductRepository, UserRepository,
  SupportRepository, Client*Repository). Feature-only repositories go in features/<feature>
  /data/repository/ with a Hilt module in features/<feature>/data/di/.
- Repositories take FirebaseFirestore in the constructor and use callbacks (onSuccess / onFailure: (
  String) -> Unit) or callbackFlow for listeners.
- Navigation: @Serializable routes in each role's nav graph (ClientRoutes/ClientNavGraph,
  AdminRootPage/AdminBottomNav, DeliveryRoutes/DeliveryNavGraph).
- Theme: AppColors, AppTextStyles, Dimens. Reuse ui/components/ (AppCard, StatusPill, Buttons,
  EmptyState, StateViews, Shimmer, TabsWithPendingBadge, ScreenTopBar, SectionHeader, dialogs,
  AppSnackbar, SwipeToConfirmButton) before creating anything new.
- Remove snapshot listeners in onCleared().
- Any Firestore field you add must be added to the matching model in models/ and its mapper.

## Security rules

- Every new collection/field needs a matching rule in firestore.rules. Clients may only write what
  they own and only the fields they need (use onlyChanges).
- After changing rules, remind me to run: firebase deploy --only firestore:rules

## Git

- Never add "Co-Authored-By" or "Generated with Claude" lines to commits or PR descriptions.
- One feature per branch. Short commit messages.
- Before coding, read the relevant files and give me a short plan. After finishing, list changed
  files and a manual test checklist.
