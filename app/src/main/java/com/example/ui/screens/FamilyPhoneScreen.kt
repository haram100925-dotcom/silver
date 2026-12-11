package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.FamilyContactEntity
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.EmergencyCallConfirmDialog
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.PoliceNavy
import com.example.ui.theme.SuccessGreen
import com.example.util.IntentHelpers

@Composable
fun FamilyPhoneScreen(
    contacts: List<FamilyContactEntity>,
    remoteSessionState: RemoteSupportSessionState,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onSaveContact: (Int, String, String, String, Boolean) -> Unit,
    onDeleteContact: (FamilyContactEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig = LocalSeniorThemeConfig.current

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<FamilyContactEntity?>(null) }
    var draftName by remember { mutableStateOf("") }
    var draftRelation by remember { mutableStateOf("아들") }
    var draftPhone by remember { mutableStateOf("") }
    var draftPrimary by remember { mutableStateOf(false) }

    var pendingEmergencyTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingCallNumber?.let { number ->
            IntentHelpers.dialOrCall(context, number, preferDirectCall = granted)
        }
        pendingCallNumber = null
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        val picked = IntentHelpers.readPickedPhoneContact(context, uri)
        if (picked != null) {
            editingContact = null
            draftName = picked.first
            draftRelation = "가족"
            draftPhone = picked.second
            draftPrimary = contacts.isEmpty()
            showEditorDialog = true
        }
    }

    fun openManualAddDialog() {
        editingContact = null
        draftName = ""
        draftRelation = "아들"
        draftPhone = ""
        draftPrimary = contacts.isEmpty()
        showEditorDialog = true
    }

    fun launchPhoneContactsPicker() {
        val pickIntent = android.content.Intent(
            android.content.Intent.ACTION_PICK,
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI
        )
        runCatching {
            contactPickerLauncher.launch(pickIntent)
        }.onFailure {
            android.widget.Toast.makeText(
                context,
                "주소록 앱을 열 수 없어 직접 입력 창을 엽니다.",
                android.widget.Toast.LENGTH_SHORT
            ).show()
            openManualAddDialog()
        }
    }

    fun initiateCall(number: String) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            IntentHelpers.dialOrCall(context, number, preferDirectCall = true)
        } else {
            pendingCallNumber = number
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "가족 전화",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "가족 전화 화면입니다. 등록된 자녀나 배우자 이름 아래의 전화 걸기 버튼을 누르면 바로 연결됩니다. 위쪽에는 119와 112 버튼도 준비되어 있습니다."
                    )
                },
                isSpeaking = isSpeaking
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { launchPhoneContactsPicker() },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("add_family_contact_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Filled.Add, contentDescription = "휴대폰 주소록에서 가족 불러오기")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Quick Emergency 119 / 112 Strip
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { pendingEmergencyTarget = "119 구급·소방" to "119" },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("family_quick_119_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmergencyCrimson,
                                contentColor = Color.White
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.Emergency, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("119 구급", style = MaterialTheme.typography.titleMedium)
                        }

                        Button(
                            onClick = { pendingEmergencyTarget = "112 경찰" to "112" },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("family_quick_112_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PoliceNavy,
                                contentColor = Color.White
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.LocalPolice, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("112 경찰", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }

                // Primary prominent import from phone address book button
                item {
                    Button(
                        onClick = { launchPhoneContactsPicker() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("pick_from_contacts_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (themeConfig.isHighContrast) Color.Black else MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 16.dp),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Contacts,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "휴대폰 주소록에서 가족 불러오기",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (contacts.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(48.dp)
                                )
                                Text(
                                    text = "아직 등록된 가족 연락처가 없습니다",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "자녀나 배우자 연락처를 추가해 두시면 버튼 한 번으로 바로 전화하고 도움 문자를 보낼 수 있습니다.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = { openManualAddDialog() },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("empty_add_contact_button"),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = Color.White,
                                        contentColor = if (themeConfig.isHighContrast) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (themeConfig.isHighContrast) Color.Black else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(vertical = 12.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("가족 연락처 직접 입력하기", style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    }
                } else {
                    items(contacts, key = { it.id }) { contact ->
                        FamilyContactCard(
                            contact = contact,
                            onCall = { initiateCall(contact.phoneNumber) },
                            onMessage = {
                                IntentHelpers.openSmsComposer(
                                    context,
                                    contact.phoneNumber,
                                    "안녕하세요, 잠시 통화 가능할까요?"
                                )
                            },
                            onEdit = {
                                editingContact = contact
                                draftName = contact.name
                                draftRelation = contact.relationship
                                draftPhone = contact.phoneNumber
                                draftPrimary = contact.isPrimaryHelp
                                showEditorDialog = true
                            },
                            onDelete = { onDeleteContact(contact) }
                        )
                    }

                    item {
                        OutlinedButton(
                            onClick = { openManualAddDialog() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("manual_add_contact_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.White,
                                contentColor = if (themeConfig.isHighContrast) Color.Black else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (themeConfig.isHighContrast) Color.Black else MaterialTheme.colorScheme.outlineVariant
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("가족 연락처 직접 입력하기", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    AdBannerFooter(
                        isEmergencyOrActiveRemote = remoteSessionState.isSharing
                    )
                    Spacer(modifier = Modifier.height(64.dp))
                }
            }
        }
    }

    if (showEditorDialog) {
        FamilyContactEditorDialog(
            isEditing = editingContact != null,
            name = draftName,
            onNameChange = { draftName = it },
            relationship = draftRelation,
            onRelationshipChange = { draftRelation = it },
            phoneNumber = draftPhone,
            onPhoneChange = { draftPhone = it },
            isPrimaryHelp = draftPrimary,
            onPrimaryChange = { draftPrimary = it },
            onDismiss = { showEditorDialog = false },
            onSave = {
                if (draftName.isNotBlank() && draftPhone.isNotBlank()) {
                    onSaveContact(
                        editingContact?.id ?: 0,
                        draftName,
                        draftRelation,
                        draftPhone,
                        draftPrimary
                    )
                    showEditorDialog = false
                }
            }
        )
    }

    pendingEmergencyTarget?.let { (label, number) ->
        EmergencyCallConfirmDialog(
            targetName = label,
            phoneNumber = number,
            onConfirm = {
                pendingEmergencyTarget = null
                initiateCall(number)
            },
            onDismiss = { pendingEmergencyTarget = null }
        )
    }
}

@Composable
private fun FamilyContactCard(
    contact: FamilyContactEntity,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val themeConfig = LocalSeniorThemeConfig.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("family_contact_card_${contact.id}"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (contact.isPrimaryHelp) 2.dp else themeConfig.cardBorderWidth,
            color = if (contact.isPrimaryHelp) MaterialTheme.colorScheme.primary else themeConfig.cardBorderColor
        ),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                text = contact.relationship,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        if (contact.isPrimaryHelp) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                color = HelpCtaGold,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = "주 보호자",
                                        tint = HelpCtaDarkText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "주 보호자",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HelpCtaDarkText
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = contact.phoneNumber,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_contact_${contact.id}")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "${contact.name} 연락처 수정")
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_contact_${contact.id}")
                    ) {
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = "${contact.name} 연락처 삭제",
                            tint = EmergencyCrimson
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCall,
                    modifier = Modifier
                        .weight(1.4f)
                        .minimumInteractiveComponentSize()
                        .testTag("call_contact_${contact.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("전화 걸기", style = MaterialTheme.typography.titleMedium)
                }

                OutlinedButton(
                    onClick = onMessage,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("sms_contact_${contact.id}"),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(vertical = 14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("문자", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyContactEditorDialog(
    isEditing: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    relationship: String,
    onRelationshipChange: (String) -> Unit,
    phoneNumber: String,
    onPhoneChange: (String) -> Unit,
    isPrimaryHelp: Boolean,
    onPrimaryChange: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) "가족 연락처 수정" else "가족 연락처 추가",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("이름 (예: 큰아들, 작은딸)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_name_input")
                )

                Text("관계 선택", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("아들", "딸", "배우자", "손주", "지인").forEach { rel ->
                        FilterChip(
                            selected = relationship == rel,
                            onClick = { onRelationshipChange(rel) },
                            label = { Text(rel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = phoneNumber,
                    onValueChange = onPhoneChange,
                    label = { Text("전화번호 (예: 010-1234-5678)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("contact_phone_input")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = isPrimaryHelp,
                        onCheckedChange = onPrimaryChange,
                        modifier = Modifier.testTag("contact_primary_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "도움 요청·긴급 문자 기본 보호자로 지정",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                enabled = name.isNotBlank() && phoneNumber.isNotBlank(),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_contact_button")
            ) {
                Text("저장하기", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text("취소", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
