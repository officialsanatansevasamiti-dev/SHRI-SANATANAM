package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AccountVault
import com.example.data.SavedAccountSession
import com.example.ui.dashboard.DashBgCream
import com.example.ui.dashboard.DashBhagwa
import com.example.ui.dashboard.DashBorderGold
import com.example.ui.dashboard.DashDarkBhagwa
import com.example.ui.dashboard.DashGold
import com.example.ui.dashboard.DashInkDark
import com.example.ui.dashboard.DashInkMuted
import com.example.ui.dashboard.DashSindoori
import com.example.ui.dashboard.DashSurfaceCream
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

private val ActiveGreen = Color(0xFF15803D)
private val ActiveGreenBg = Color(0xFFDCFCE7)

/**
 * Multi-account switcher dialog supporting up to [AccountVault.MAX_SAVED_ACCOUNTS] (10)
 * simultaneously logged-in Shri Sanatanam accounts on one device.
 */
@Composable
fun AccountSwitcherDialog(
    accounts: List<SavedAccountSession>,
    activeAccountKey: String,
    isHindi: Boolean = true,
    onDismiss: () -> Unit,
    onSelectAccount: (SavedAccountSession) -> Unit,
    onLogoutAccount: (SavedAccountSession) -> Unit,
    onAddAccountLogin: () -> Unit,
    onAddAccountRegister: () -> Unit
) {
    val limitReached = accounts.size >= AccountVault.MAX_SAVED_ACCOUNTS

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = DashBgCream,
            shadowElevation = 14.dp,
            border = BorderStroke(1.5.dp, DashGold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("account_switcher_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(DashSindoori, DashDarkBhagwa, DashBhagwa))
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwitchAccount,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHindi) "खाता बदलें (Switch Account)" else "Switch Account",
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontSize = 18.sp,
                                        color = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isHindi) {
                                        "एक साथ अधिकतम ${AccountVault.MAX_SAVED_ACCOUNTS} खाते जुड़े रह सकते हैं"
                                    } else {
                                        "Keep up to ${AccountVault.MAX_SAVED_ACCOUNTS} accounts signed in"
                                    },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.sp,
                                        color = Color.White.copy(alpha = 0.9f)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            modifier = Modifier.testTag("account_switcher_count_badge")
                        ) {
                            Text(
                                text = "${accounts.size} / ${AccountVault.MAX_SAVED_ACCOUNTS}",
                                maxLines = 1,
                                softWrap = false,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color.White
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("account_switcher_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isHindi) "बंद करें" else "Close",
                                tint = Color.White
                            )
                        }
                    }
                }

                // Accounts List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    if (accounts.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DashSurfaceCream,
                            border = BorderStroke(1.dp, DashBorderGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isHindi) {
                                    "अभी कोई खाता लॉगिन नहीं है। नीचे से नया खाता जोड़ें।"
                                } else {
                                    "No accounts saved yet. Add an account below."
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 13.sp,
                                    color = DashInkMuted
                                ),
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(accounts, key = { it.accountKey }) { acc ->
                                val isActive = acc.accountKey.equals(activeAccountKey, ignoreCase = true)
                                SavedAccountRow(
                                    account = acc,
                                    isActive = isActive,
                                    isHindi = isHindi,
                                    onSelect = { onSelectAccount(acc) },
                                    onLogout = { onLogoutAccount(acc) }
                                )
                            }
                        }
                    }

                    if (limitReached) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFFF3CD),
                            border = BorderStroke(1.dp, DashGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("account_switcher_limit_notice")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = DashDarkBhagwa,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isHindi) {
                                        "अधिकतम 10 अकाउंट जुड़े हैं। नया जोड़ने से पहले किसी एक को लॉगआउट करें।"
                                    } else {
                                        "Maximum 10 accounts linked. Log out one to add another."
                                    },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                        color = DashInkDark
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = DashBorderGold)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Add Account Buttons
                    Button(
                        onClick = onAddAccountLogin,
                        enabled = !limitReached,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DashBhagwa,
                            contentColor = Color.White,
                            disabledContainerColor = DashBorderGold,
                            disabledContentColor = DashInkMuted
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("account_switcher_add_login_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHindi) "+ नया अकाउंट लॉगिन करें" else "+ Add Account (Login)",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = onAddAccountRegister,
                        enabled = !limitReached,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (limitReached) DashBorderGold else DashDarkBhagwa
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("account_switcher_add_register_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonAdd,
                            contentDescription = null,
                            tint = if (limitReached) DashInkMuted else DashDarkBhagwa,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isHindi) "+ नया रजिस्ट्रेशन करें" else "+ Add Account (Register)",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = if (limitReached) DashInkMuted else DashDarkBhagwa
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedAccountRow(
    account: SavedAccountSession,
    isActive: Boolean,
    isHindi: Boolean,
    onSelect: () -> Unit,
    onLogout: () -> Unit
) {
    val handle = account.username.ifBlank { account.identity.ifBlank { account.email } }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isActive) Color.White else DashSurfaceCream,
        shadowElevation = if (isActive) 3.dp else 0.dp,
        border = BorderStroke(
            width = if (isActive) 1.6.dp else 1.dp,
            color = if (isActive) DashBhagwa else DashBorderGold
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .testTag("account_row_${account.accountKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(
                        width = if (isActive) 2.dp else 1.dp,
                        color = if (isActive) ActiveGreen else DashGold,
                        shape = CircleShape
                    )
            ) {
                RemoteCircleImage(
                    url = account.photoUrl,
                    contentDescription = account.displayName,
                    fallbackRes = R.drawable.shri_sanatanam_logo,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.displayName.ifBlank { handle },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = DashInkDark
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (handle.isNotBlank()) {
                        Text(
                            text = if (handle.contains("@")) handle else "@$handle",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.5.sp,
                                color = DashInkMuted
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    if (isActive) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ActiveGreenBg
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = ActiveGreen,
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isHindi) "सक्रिय" else "Active",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = ActiveGreen
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            TextButton(
                onClick = onLogout,
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("account_logout_${account.accountKey}")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = if (isHindi) "लॉगआउट" else "Logout",
                    tint = DashInkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = if (isHindi) "हटाएं" else "Logout",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        color = DashInkMuted
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
