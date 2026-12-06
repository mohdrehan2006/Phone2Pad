
package com.mohdrehan.phone2pad

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohdrehan.phone2pad.ui.theme.Phone2PadTheme

// Application colour palette
private val AppBackground = Color(0xFF080B14)
private val PanelBackground = Color(0xFF111827)
private val MutedText = Color(0xFF929BB0)
private val PlayStationBlue = Color(0xFF397BFF)
private val XboxGreen = Color(0xFF35B86B)

// Controller types
enum class ControllerType {
    PLAYSTATION,
    XBOX
}

// Main Android activity
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            Phone2PadTheme {
                Phone2PadApp()
            }
        }
    }
}

// Main application controller
@Composable
fun Phone2PadApp() {

    var selectedController by remember {
        mutableStateOf<ControllerType?>(null)
    }

    var showControllerScreen by remember {
        mutableStateOf(false)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = AppBackground
    ) {

        if (showControllerScreen && selectedController != null) {

            ControllerPlaceholderScreen(
                controller = selectedController!!,
                onBack = {
                    showControllerScreen = false
                }
            )

        } else {

            ControllerSelectionScreen(
                selectedController = selectedController,

                onControllerSelected = {
                    selectedController = it
                },

                onContinue = {
                    if (selectedController != null) {
                        showControllerScreen = true
                    }
                }
            )
        }
    }
}

// Controller selection screen
@Composable
fun ControllerSelectionScreen(
    selectedController: ControllerType?,
    onControllerSelected: (ControllerType) -> Unit,
    onContinue: () -> Unit
) {

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(24.dp)
    ) {

        val isLandscape = maxWidth > maxHeight

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = "PHONE2PAD",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "SELECT YOUR CONTROLLER",
                color = MutedText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(28.dp))

            if (isLandscape) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {

                    ControllerCard(
                        modifier = Modifier.weight(1f),
                        controller = ControllerType.PLAYSTATION,
                        selected = selectedController ==
                                ControllerType.PLAYSTATION,
                        onClick = {
                            onControllerSelected(
                                ControllerType.PLAYSTATION
                            )
                        }
                    )

                    ControllerCard(
                        modifier = Modifier.weight(1f),
                        controller = ControllerType.XBOX,
                        selected = selectedController ==
                                ControllerType.XBOX,
                        onClick = {
                            onControllerSelected(
                                ControllerType.XBOX
                            )
                        }
                    )
                }

            } else {

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {

                    ControllerCard(
                        modifier = Modifier.fillMaxWidth(),
                        controller = ControllerType.PLAYSTATION,
                        selected = selectedController ==
                                ControllerType.PLAYSTATION,
                        onClick = {
                            onControllerSelected(
                                ControllerType.PLAYSTATION
                            )
                        }
                    )

                    ControllerCard(
                        modifier = Modifier.fillMaxWidth(),
                        controller = ControllerType.XBOX,
                        selected = selectedController ==
                                ControllerType.XBOX,
                        onClick = {
                            onControllerSelected(
                                ControllerType.XBOX
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            Button(
                onClick = onContinue,
                enabled = selectedController != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PlayStationBlue,
                    disabledContainerColor = Color(0xFF263044)
                )
            ) {

                Text(
                    text = "CONTINUE",
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "CHOOSE YOUR GAMING EXPERIENCE",
                color = MutedText,
                fontSize = 9.sp,
                letterSpacing = 1.5.sp
            )
        }
    }
}

// Reusable controller selection card
@Composable
fun ControllerCard(
    modifier: Modifier = Modifier,
    controller: ControllerType,
    selected: Boolean,
    onClick: () -> Unit
) {

    val isPlayStation =
        controller == ControllerType.PLAYSTATION

    val accentColor = if (isPlayStation) {
        PlayStationBlue
    } else {
        XboxGreen
    }

    val cardTitle = if (isPlayStation) {
        "PLAYSTATION"
    } else {
        "XBOX"
    }

    val cardDescription = if (isPlayStation) {
        "Classic PlayStation control layout"
    } else {
        "Classic Xbox control layout"
    }

    val symbol = if (isPlayStation) "PS" else "XB"

    Card(
        modifier = modifier
            .height(155.dp)
            .clickable(onClick = onClick)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    accentColor
                } else {
                    Color(0xFF293449)
                },
                shape = RoundedCornerShape(18.dp)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = PanelBackground
        )
    ) {

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            Text(
                text = symbol,
                color = accentColor,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = cardTitle,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp
            )

            Spacer(modifier = Modifier.height(5.dp))

            Text(
                text = cardDescription,
                color = MutedText,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
            )

            if (selected) {

                Spacer(modifier = Modifier.height(7.dp))

                Text(
                    text = "SELECTED",
                    color = accentColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }
        }
    }
}

// Temporary destination screen
@Composable
fun ControllerPlaceholderScreen(
    controller: ControllerType,
    onBack: () -> Unit
) {

    val isPlayStation =
        controller == ControllerType.PLAYSTATION

    val accentColor = if (isPlayStation) {
        PlayStationBlue
    } else {
        XboxGreen
    }

    val controllerName = if (isPlayStation) {
        "PLAYSTATION"
    } else {
        "XBOX"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {

        Text(
            text = controllerName,
            color = accentColor,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 3.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Controller interface will be built here.",
            color = Color.White,
            fontSize = 15.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(30.dp))

        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor
            )
        ) {

            Text("BACK TO SELECTION")
        }
    }
}
