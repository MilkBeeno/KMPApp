package com.hlc.kmpapp.designsystem.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.hlc.kmpapp.resources.Res
import com.hlc.kmpapp.resources.ic_camera
import com.hlc.kmpapp.resources.ic_google
import com.hlc.kmpapp.resources.ic_visibility
import com.hlc.kmpapp.resources.ic_visibility_off
import org.jetbrains.compose.resources.vectorResource

/**
 * 应用用到的图标，页面只从这里取。
 *
 * material-icons-core 里有的直接用；没有的（眼睛、相机、Google）放在 `composeResources/drawable/`。
 */
internal object KmpIcons {
    val ArrowDropDown: ImageVector get() = Icons.Filled.ArrowDropDown
    val Back: ImageVector get() = Icons.AutoMirrored.Filled.ArrowBack
    val Check: ImageVector get() = Icons.Filled.Check
    val ChevronRight: ImageVector get() = Icons.AutoMirrored.Filled.KeyboardArrowRight
    val Close: ImageVector get() = Icons.Filled.Close
    val Email: ImageVector get() = Icons.Filled.Email
    val Person: ImageVector get() = Icons.Filled.Person
    val Phone: ImageVector get() = Icons.Filled.Phone
    val Refresh: ImageVector get() = Icons.Filled.Refresh
    val Search: ImageVector get() = Icons.Filled.Search
    val Settings: ImageVector get() = Icons.Filled.Settings

    val Visibility: ImageVector @Composable get() = vectorResource(Res.drawable.ic_visibility)
    val VisibilityOff: ImageVector @Composable get() = vectorResource(Res.drawable.ic_visibility_off)
    val Camera: ImageVector @Composable get() = vectorResource(Res.drawable.ic_camera)

    /** Google 官方四色标识，显示时不要着色（tint 用 `Color.Unspecified`）。 */
    val Google: ImageVector @Composable get() = vectorResource(Res.drawable.ic_google)
}
