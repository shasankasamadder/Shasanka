package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.model.PostCategory
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.CharcoalSecondary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCardSurface
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import java.io.File

/**
 * Strict Image-Only public post composer across the 5 mandatory categories:
 * Politics, News, Personal Image, Weather Update, Sports Update.
 * Requires 1 Image (Photo Picker Gallery or Camera) + Title + Description.
 * Text-only and video posts are strictly blocked.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    pickedImagePath: String?,
    isUploadingImage: Boolean,
    onImageSelected: (Uri) -> Unit,
    onClearImage: () -> Unit,
    onPublish: (PostCategory, String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(PostCategory.NEWS) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    // Zero-permission Android Photo Picker (ImageOnly — blocks video)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) onImageSelected(uri) },
    )

    // Camera capture via scoped FileProvider
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
        onResult = { success ->
            val captured = pendingCameraUri
            if (success && captured != null) {
                onImageSelected(captured)
            }
        },
    )

    fun launchCameraCapture() {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        pendingCameraUri = uri
        cameraLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted) launchCameraCapture()
        },
    )

    val canPublish = !pickedImagePath.isNullOrBlank() &&
        title.isNotBlank() &&
        description.isNotBlank() &&
        !isUploadingImage

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column {
                Text(
                    text = "Publish Public Image Post",
                    style = MaterialTheme.typography.headlineSmall,
                    color = CharcoalPrimary,
                )
                Text(
                    text = "Strictly 1 Image + Title + Description across 5 categories. Video and text-only posts are disabled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalSecondary,
                )
            }

            // Monetization Auto-Activation Banner
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SuccessGreenContainer)
                    .padding(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MonetizationOn,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Ad monetization activates automatically from your very 1st published post!",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = CharcoalPrimary,
                )
            }

            // 1. Required Image Section (Gallery Photo Picker + Camera)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SoftCardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "1. ATTACH IMAGE (REQUIRED — IMAGE ONLY)",
                    style = MaterialTheme.typography.labelMedium,
                    color = CharcoalPrimary,
                )

                if (!pickedImagePath.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                    ) {
                        AsyncImage(
                            model = File(pickedImagePath),
                            contentDescription = "Selected post image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        IconButton(
                            onClick = onClearImage,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(PureWhite.copy(alpha = 0.92f)),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove image",
                                tint = CharcoalPrimary,
                            )
                        }
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(PureWhite)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp)),
                    ) {
                        if (isUploadingImage) {
                            CircularProgressIndicator(color = BrandBlue)
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(34.dp),
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Select 1 photo from Gallery or capture via Camera",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMuted,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_pick_gallery_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Gallery", color = CharcoalPrimary)
                    }

                    OutlinedButton(
                        onClick = {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_take_camera_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Camera", color = CharcoalPrimary)
                    }
                }
            }

            // 2. Mandatory 5-Category Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. SELECT CATEGORY (REQUIRED — 5 CATEGORIES)",
                    style = MaterialTheme.typography.labelMedium,
                    color = CharcoalPrimary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PostCategory.entries.forEach { category ->
                        val selected = selectedCategory == category
                        Box(
                            modifier = Modifier
                                .testTag("create_category_${category.key}")
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) category.accentColor else SoftCardSurface)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) category.accentColor else HairlineBorder,
                                    shape = RoundedCornerShape(50),
                                )
                                .clickable { selectedCategory = category }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) PureWhite else CharcoalPrimary,
                            )
                        }
                    }
                }
            }

            // 3. Title (Required) & Description (Required)
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 160) title = it },
                label = { Text("3. Post Title (Required)") },
                placeholder = { Text("Enter a clear headline…", color = SlateMuted) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = lightFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_title_input"),
            )

            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 4000) description = it },
                label = { Text("4. Post Description (Required)") },
                placeholder = {
                    Text(
                        "Write full post details, scores, weather info, emojis, and #hashtags…",
                        color = SlateMuted,
                    )
                },
                minLines = 5,
                maxLines = 12,
                shape = RoundedCornerShape(14.dp),
                colors = lightFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_description_input"),
            )

            // Publish Button
            Button(
                onClick = {
                    onPublish(selectedCategory, title, description)
                    title = ""
                    description = ""
                },
                enabled = canPublish,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlue,
                    contentColor = PureWhite,
                    disabledContainerColor = SoftCardSurface,
                    disabledContentColor = SlateMuted,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("create_publish_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Publish,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Publish Public Post",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
