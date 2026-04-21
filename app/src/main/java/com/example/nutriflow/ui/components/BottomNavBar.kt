package com.example.nutriflow.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.nutriflow.navigation.BottomNavItem
import com.example.nutriflow.ui.theme.Primary
import com.example.nutriflow.ui.theme.TextSecondary

/**
 * Bottom navigation bar matching the recipe_matching_discovery design
 * Features:
 * - Frosted glass background effect
 * - Centered elevated scan button
 * - Clean icon & label styling
 * - Home indicator bar at bottom
 */
@Composable
fun NutriFlowBottomNavBar(
    currentRoute: String?,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        shadowElevation = 8.dp,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            // Top border line - Increased height and opacity for better visibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp) // Increased from 2.dp
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)) // Increased from 0.3f
            )
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .padding(top = 8.dp), // Added some top padding to the items
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem.entries.forEach { item ->
                    val isSelected = currentRoute == item.route
                    val isScanButton = item == BottomNavItem.SCAN

                    if (isScanButton) {
                        // Centered floating scan button
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .offset(y = (-16).dp), // Slightly more offset
                            contentAlignment = Alignment.Center
                        ) {
                            FloatingActionButton(
                                onClick = { onItemClick(item.route) },
                                containerColor = Color(0xFF111813),
                                contentColor = Color.White,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(56.dp)
                                    .shadow(
                                        elevation = 12.dp,
                                        shape = CircleShape,
                                        ambientColor = Color.Black.copy(alpha = 0.3f),
                                        spotColor = Color.Black.copy(alpha = 0.3f)
                                    ),
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 0.dp,
                                    pressedElevation = 4.dp
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCodeScanner,
                                    contentDescription = item.label,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    } else {
                        // Regular nav item
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onItemClick(item.route) }
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = getIconForNavItem(item, isSelected),
                                contentDescription = item.label,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    TextSecondary.copy(alpha = 0.6f)
                                },
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    TextSecondary.copy(alpha = 0.6f)
                                }
                            )
                        }
                    }
                }
            }
            
            // Home indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.2f))
                )
            }
            
            // Safe area padding
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun getIconForNavItem(item: BottomNavItem, isSelected: Boolean): ImageVector {
    return when (item) {
        BottomNavItem.HOME -> if (isSelected) Icons.Filled.Home else Icons.Outlined.Home
        BottomNavItem.RECIPES -> if (isSelected) Icons.Filled.RestaurantMenu else Icons.Outlined.RestaurantMenu
        BottomNavItem.SCAN -> Icons.Filled.QrCodeScanner
        BottomNavItem.SHOPPING -> if (isSelected) Icons.Filled.Checklist else Icons.Outlined.Checklist
        BottomNavItem.PROFILE -> if (isSelected) Icons.Filled.Person else Icons.Outlined.Person
    }
}
