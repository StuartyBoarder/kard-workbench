package io.github.stuartyboarder.kardworkbench.app.common.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mikepenz.aboutlibraries.ui.compose.LibraryDefaults
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import com.mikepenz.aboutlibraries.ui.compose.m3.libraryColors
import com.mikepenz.aboutlibraries.ui.compose.m3.style.m3VariantColors
import com.mikepenz.aboutlibraries.ui.compose.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.style.DefaultLibraryActionBadges
import io.github.stuartyboarder.kardworkbench.app.common.KardReaderIntent
import io.github.stuartyboarder.kardworkbench.app.common.PrimaryButton
import io.github.stuartyboarder.kardworkbench.app.common.SectionBadge
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.Res
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.about_title
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.app_version
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.close
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.data_attribution
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.open_government_licence
import io.github.stuartyboarder.kardworkbench.app.common.generated.resources.open_source_dependencies
import org.jetbrains.compose.resources.stringResource

private const val OPEN_GOV_LICENCE =
    "https://www.nationalarchives.gov.uk/doc/open-government-licence/version/3/"

@Composable
fun aboutDialog(
    isVisible: Boolean,
    version: String,
    appLicense: String,
    librariesJson: String,
    send: (KardReaderIntent) -> Unit,
) {
    if (!isVisible) return

    val libraries by produceLibraries { librariesJson }

    Dialog(
        onDismissRequest = { send(KardReaderIntent.DismissAbout) },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f).fillMaxSize(0.9f),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
        ) {
            Column(
                Modifier.fillMaxSize().padding(20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionBadge("i")
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(Res.string.about_title), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.weight(1f))
                    PrimaryButton(stringResource(Res.string.close), onClick = { send(KardReaderIntent.DismissAbout) })
                }
                Spacer(Modifier.height(14.dp))
                Card(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LibrariesContainer(
                        libraries = libraries,
                        modifier = Modifier.fillMaxSize(),
                        colors =
                            LibraryDefaults.libraryColors(
                                libraryBackgroundColor = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        variantColors =
                            LibraryDefaults.m3VariantColors(
                                rowBackground = MaterialTheme.colorScheme.surfaceContainer,
                            ),
                        actionLabels = DefaultLibraryActionBadges.copy(sourceEnabled = false),
                        header = {
                            item {
                                Column(Modifier.padding(18.dp)) {
                                    Text(
                                        stringResource(Res.string.app_version, version),
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    val licence = stringResource(Res.string.open_government_licence)
                                    val attribution = stringResource(Res.string.data_attribution, licence)
                                    Text(
                                        text =
                                            buildAnnotatedString {
                                                append(attribution.substringBefore(licence))
                                                withLink(
                                                    LinkAnnotation.Url(
                                                        url = OPEN_GOV_LICENCE,
                                                    ),
                                                ) {
                                                    append(licence)
                                                }
                                                append(attribution.substringAfter(licence))
                                            },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(appLicense, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(18.dp))
                                    Text(
                                        stringResource(Res.string.open_source_dependencies),
                                        style = MaterialTheme.typography.titleMedium,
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
