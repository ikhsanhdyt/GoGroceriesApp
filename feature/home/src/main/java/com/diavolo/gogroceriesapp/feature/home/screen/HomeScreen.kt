package com.diavolo.gogroceriesapp.feature.home.screen

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.Icons.Outlined
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.diavolo.gogroceriesapp.core.entity.common.Money
import com.diavolo.gogroceriesapp.core.entity.grocery.GroceryList
import com.diavolo.gogroceriesapp.core.entity.grocery.ListStatus
import com.diavolo.gogroceriesapp.core.navigation.action.NavigationAction
import com.diavolo.gogroceriesapp.core.navigation.action.navigateTo
import com.diavolo.gogroceriesapp.core.navigation.navargs.analytics.AnalyticsNavArgs
import com.diavolo.gogroceriesapp.core.navigation.navargs.categories.CategoriesNavArgs
import com.diavolo.gogroceriesapp.core.navigation.navargs.listdetail.ListDetailNavArgs
import com.diavolo.gogroceriesapp.core.ui.component.AppButton
import com.diavolo.gogroceriesapp.core.ui.component.AppTextField
import com.diavolo.gogroceriesapp.feature.home.state.HomeUiState
import com.diavolo.gogroceriesapp.feature.home.viewmodel.HomeEvent
import com.diavolo.gogroceriesapp.feature.home.viewmodel.HomeViewModel

@Composable
fun HomeRoute(
    navAction: (NavigationAction) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var sheetMode by remember { mutableStateOf<ListSheetMode?>(null) }
    val openSheet = { mode: ListSheetMode ->
        viewModel.clearCreationError()
        sheetMode = mode
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.ListCreated -> sheetMode = null
                is HomeEvent.ListCopied -> {
                    sheetMode = null
                    navAction.navigateTo(ListDetailNavArgs(event.listId))
                }
            }
        }
    }

    HomeScreen(
        uiState = uiState,
        onCreateListClick = { openSheet(ListSheetMode.Create) },
        onCopyListClick = { source -> openSheet(ListSheetMode.Copy(source)) },
        onRetryClick = viewModel::retryLoading,
        onListClick = { listId -> navAction.navigateTo(ListDetailNavArgs(listId)) },
        onAnalyticsClick = { navAction.navigateTo(AnalyticsNavArgs) },
        onCategoriesClick = { navAction.navigateTo(CategoriesNavArgs) }
    )

    when (val mode = sheetMode) {
        null -> Unit
        ListSheetMode.Create -> CreateListSheet(
            onDismiss = { sheetMode = null },
            isCreating = uiState.isCreating,
            errorMessage = uiState.creationError,
            onCreateList = viewModel::createList
        )
        is ListSheetMode.Copy -> CreateListSheet(
            onDismiss = { sheetMode = null },
            isCreating = uiState.isCreating,
            errorMessage = uiState.creationError,
            onCreateList = { name, budget -> viewModel.copyList(mode.source.id, name, budget) },
            title = "Copy list",
            subtitle = "Items are copied unchecked, ready for a new trip.",
            initialName = "${mode.source.name} (copy)",
            initialBudget = mode.source.budgetRupiah,
            confirmLabel = "Copy list",
            inProgressLabel = "Copying list..."
        )
    }
}

private sealed interface ListSheetMode {
    data object Create : ListSheetMode
    data class Copy(val source: GroceryList) : ListSheetMode
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onCreateListClick: () -> Unit,
    onRetryClick: () -> Unit,
    onListClick: (Long) -> Unit,
    onAnalyticsClick: () -> Unit,
    onCategoriesClick: () -> Unit,
    modifier: Modifier = Modifier,
    onCopyListClick: (GroceryList) -> Unit = {}
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "My shopping lists",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Plan smarter, shop easier",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onCategoriesClick) {
                        Icon(
                            imageVector = Outlined.Category,
                            contentDescription = "Manage categories"
                        )
                    }
                    IconButton(onClick = onAnalyticsClick) {
                        Icon(
                            imageVector = Outlined.BarChart,
                            contentDescription = "Open budget analytics"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (uiState.lists.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = onCreateListClick,
                    icon = { Icon(Outlined.Add, contentDescription = null) },
                    text = { Text("New list") },
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            }
        }
    ) { contentPadding ->
        when {
            uiState.isLoading -> LoadingContent(contentPadding)
            uiState.loadError != null -> LoadErrorContent(
                contentPadding = contentPadding,
                message = uiState.loadError,
                onRetryClick = onRetryClick
            )
            uiState.lists.isEmpty() -> EmptyListsContent(
                contentPadding = contentPadding,
                onCreateListClick = onCreateListClick
            )
            else -> HomeContent(
                lists = uiState.lists,
                contentPadding = contentPadding,
                onListClick = onListClick,
                onCopyListClick = onCopyListClick
            )
        }
    }
}

@Composable
private fun LoadErrorContent(
    contentPadding: PaddingValues,
    message: String,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "We couldn't load your lists",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRetryClick) {
            Text("Try again")
        }
    }
}

@Composable
private fun LoadingContent(contentPadding: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun EmptyListsContent(
    contentPadding: PaddingValues,
    onCreateListClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.size(88.dp),
            shape = RoundedCornerShape(28.dp),
            color = colorScheme.primaryContainer
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                contentDescription = null,
                modifier = Modifier.padding(24.dp),
                tint = colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.height(24.dp))
        Text(
            text = "Your next trip starts here",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Create a list to organize your groceries, track progress, and stay on budget.",
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        AppButton(
            startIcon = Outlined.Add,
            modifier = Modifier.fillMaxWidth(),
            text = "Create your first list"
        ) { onCreateListClick() }
    }
}

@Composable
private fun HomeContent(
    lists: List<GroceryList>,
    contentPadding: PaddingValues,
    onListClick: (Long) -> Unit,
    onCopyListClick: (GroceryList) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            top = contentPadding.calculateTopPadding() + 8.dp,
            end = 20.dp,
            bottom = contentPadding.calculateBottomPadding() + 88.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Your lists",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }
        items(count = lists.size, key = { index -> lists[index].id }) { index ->
            GroceryListCard(
                list = lists[index],
                onClick = { onListClick(lists[index].id) },
                onCopyClick = { onCopyListClick(lists[index]) }
            )
        }
    }
}

@Composable
private fun GroceryListCard(
    list: GroceryList,
    onClick: () -> Unit,
    onCopyClick: () -> Unit
) {
    val totalItems = list.items.size
    val completedItems = list.items.count { it.isChecked }
    val progress = if (totalItems == 0) 0f else completedItems.toFloat() / totalItems

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = list.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$totalItems ${if (totalItems == 1) "item" else "items"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
                ListStatusChip(status = list.status)
                ListCardMenu(onCopyClick = onCopyClick)
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = colorScheme.primary,
                trackColor = colorScheme.surfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (totalItems == 0) "Add items when you're ready" else "$completedItems of $totalItems items complete",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant
            )
            list.budgetRupiah?.let { budget ->
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = colorScheme.surfaceVariant)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colorScheme.primary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Budget ${Money(budget)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ListCardMenu(onCopyClick: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                imageVector = Outlined.MoreVert,
                contentDescription = "More options"
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Copy list") },
                leadingIcon = { Icon(Outlined.ContentCopy, contentDescription = null) },
                onClick = {
                    expanded = false
                    onCopyClick()
                }
            )
        }
    }
}

@Composable
private fun ListStatusChip(status: ListStatus) {
    val (label, icon) = when (status) {
        ListStatus.Draft -> "Draft" to Icons.AutoMirrored.Outlined.FormatListBulleted
        ListStatus.Active -> "Active" to Icons.AutoMirrored.Outlined.ReceiptLong
        ListStatus.Completed -> "Completed" to Outlined.CheckCircle
        ListStatus.Archived -> "Archived" to Icons.AutoMirrored.Outlined.ReceiptLong
    }
    AssistChip(
        onClick = {},
        label = { Text(label) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (status == ListStatus.Active) {
                colorScheme.primaryContainer
            } else {
                colorScheme.surfaceVariant
            },
            labelColor = if (status == ListStatus.Active) {
                colorScheme.onPrimaryContainer
            } else {
                colorScheme.onSurfaceVariant
            },
            leadingIconContentColor = if (status == ListStatus.Active) {
                colorScheme.onPrimaryContainer
            } else {
                colorScheme.onSurfaceVariant
            }
        ),
        border = null
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun CreateListSheet(
    onDismiss: () -> Unit,
    isCreating: Boolean,
    errorMessage: String?,
    onCreateList: (name: String, budgetRupiah: Long?) -> Unit,
    title: String = "Create a new list",
    subtitle: String = "Give this trip a clear name. You can add groceries next.",
    initialName: String = "",
    initialBudget: Long? = null,
    confirmLabel: String = "Create list",
    inProgressLabel: String = "Creating list..."
) {
    var name by remember { mutableStateOf(initialName) }
    var budget by remember { mutableStateOf(initialBudget?.toString().orEmpty()) }
    var showNameError by remember { mutableStateOf(false) }
    var isBudgetFocused by remember { mutableStateOf(false) }
    val budgetBringIntoViewRequester = remember { BringIntoViewRequester() }
    val focusManager = LocalFocusManager.current
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    val parsedBudget = budget.trim().toLongOrNull()
    val budgetIsInvalid = budget.isNotBlank() && (parsedBudget == null || parsedBudget < 0)

    LaunchedEffect(isBudgetFocused, imeBottom) {
        if (isBudgetFocused && imeBottom > 0) {
            budgetBringIntoViewRequester.bringIntoView()
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            AppTextField(
                value = name,
                onValueChange = {
                    name = it
                    if (it.isNotBlank()) showNameError = false
                },
                modifier = Modifier.fillMaxWidth(),
                label = "List name",
                placeholder = "e.g. Weekly groceries",
                errorText = if (showNameError) "Enter a name for your list." else null
            )
            Spacer(Modifier.height(12.dp))
            AppTextField(
                value = budget,
                onValueChange = { budget = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(budgetBringIntoViewRequester)
                    .onFocusChanged { isBudgetFocused = it.isFocused },
                label = "Budget (optional)",
                isCurrency = true,
                prefix = "Rp ",
                placeholder = "0",
                errorText = if (budgetIsInvalid) "Enter a valid budget." else null,
                helperText = "Set a limit for this shopping trip.",
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )
            Spacer(Modifier.height(24.dp))
            errorMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.error
                )
                Spacer(Modifier.height(12.dp))
            }
            Button(
                onClick = {
                    if (name.isBlank()) {
                        showNameError = true
                    } else if (!budgetIsInvalid) {
                        onCreateList(name, parsedBudget)
                    }
                },
                enabled = !isCreating,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                )
            ) {
                Text(if (isCreating) inProgressLabel else confirmLabel)
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Cancel")
            }
        }
    }
}
