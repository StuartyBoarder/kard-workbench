package io.github.stuartyboarder.kardworkbench.ui.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindow
import androidx.compose.ui.window.rememberDialogState
import com.mikepenz.aboutlibraries.ui.compose.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.chipColors
import com.mikepenz.aboutlibraries.ui.compose.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.style.DefaultLibraryActionBadges
import io.github.stuartyboarder.kardworkbench.ui.AppSelectionColors
import io.github.stuartyboarder.kardworkbench.ui.AppShapes
import io.github.stuartyboarder.kardworkbench.ui.AppTypography
import io.github.stuartyboarder.kardworkbench.ui.AppVersion
import io.github.stuartyboarder.kardworkbench.ui.DarkColors
import io.github.stuartyboarder.kardworkbench.ui.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.ui.Palette
import io.github.stuartyboarder.kardworkbench.ui.components.primaryButton
import io.github.stuartyboarder.kardworkbench.ui.components.sectionBadge

private const val OPEN_GOV_LICENCE = "https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/"

private const val STATION_LOOKUP =
    "Station lookup data (stations.json) contains public sector information from the Office of Rail and Road licensed under the "

@Composable
internal fun aboutDialog(
    isVisible: Boolean,
    send: (KardReaderIntent) -> Unit,
) {
    if (!isVisible) return

    val appLicense = remember { OpenSourceLicenses.appLicense() }
    val libraries by produceLibraries { OpenSourceLicenses.librariesJson() }

    DialogWindow(
        onCloseRequest = { send(KardReaderIntent.DismissAbout) },
        state = rememberDialogState(width = 860.dp, height = 680.dp),
        title = "About Kard Workbench",
    ) {
        MaterialTheme(colors = DarkColors, typography = AppTypography, shapes = AppShapes) {
            CompositionLocalProvider(LocalTextSelectionColors provides AppSelectionColors) {
                Column(
                    Modifier.fillMaxSize().background(Palette.Background).padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        sectionBadge("i", Palette.Primary)
                        Spacer(Modifier.width(10.dp))
                        Text("About Kard Workbench", style = MaterialTheme.typography.subtitle1)
                        Spacer(Modifier.weight(1f))
                        primaryButton("CLOSE", onClick = { send(KardReaderIntent.DismissAbout) })
                    }
                    Spacer(Modifier.height(14.dp))
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(18.dp),
                        backgroundColor = Palette.Surface,
                        border = BorderStroke(1.dp, Palette.Border),
                        elevation = 8.dp,
                    ) {
                        LibrariesContainer(
                            libraries = libraries,
                            modifier = Modifier.fillMaxSize(),
                            colors =
                                LibraryDefaults.libraryColors(
                                    libraryBackgroundColor = Palette.Surface,
                                    libraryContentColor = Palette.Text,
                                    versionChipColors =
                                        LibraryDefaults.chipColors(
                                            containerColor = Palette.PrimaryDeep,
                                            contentColor = Color.White,
                                        ),
                                    licenseChipColors =
                                        LibraryDefaults.chipColors(
                                            containerColor = Palette.Success.copy(alpha = 0.18f),
                                            contentColor = Palette.Success,
                                        ),
                                    fundingChipColors =
                                        LibraryDefaults.chipColors(
                                            containerColor = Palette.Secondary.copy(alpha = 0.18f),
                                            contentColor = Palette.Secondary,
                                        ),
                                    dialogBackgroundColor = Palette.Surface,
                                    dialogContentColor = Palette.Text,
                                    dialogConfirmButtonColor = Palette.Primary,
                                ),
                            actionLabels = DefaultLibraryActionBadges.copy(sourceEnabled = false),
                            header = {
                                item {
                                    Column(Modifier.padding(18.dp)) {
                                        Text(
                                            "Kard Workbench ${AppVersion.current}",
                                            style = MaterialTheme.typography.subtitle1,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text =
                                                buildAnnotatedString {
                                                    append(STATION_LOOKUP)
                                                    withLink(
                                                        LinkAnnotation.Url(
                                                            url = OPEN_GOV_LICENCE,
                                                            styles =
                                                                TextLinkStyles(
                                                                    style =
                                                                        SpanStyle(
                                                                            color = MaterialTheme.colors.primary,
                                                                            textDecoration = TextDecoration.Underline,
                                                                        ),
                                                                ),
                                                        ),
                                                    ) {
                                                        append("Open Government Licence v3.0")
                                                    }
                                                    append(".")
                                                },
                                            style = MaterialTheme.typography.body1,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            "MIT License",
                                            style = MaterialTheme.typography.overline.copy(color = Palette.Primary),
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(appLicense, style = MaterialTheme.typography.body2)
                                        Spacer(Modifier.height(18.dp))
                                        Text(
                                            "Open-source dependencies",
                                            style = MaterialTheme.typography.subtitle1,
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
