# BeanLog navigation reference — before Bluetooth scale button

Captured from commit `0c782c997e571684cc64ae5941ac2b9263abc550` (parent of the Bluetooth scale implementation).

This is the original `SectionSwitchBar` implementation, retained so the pre-scale navigation buttons can be restored if needed. This is a reference copy only; it is not compiled by the app.

```kotlin
private fun SectionSwitchBar(
    label: String,
    isRoasters: Boolean,
    onClick: () -> Unit,
    onAdd: (() -> Unit)? = null
) {
    Surface(
        color = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onClick,
                modifier = Modifier.width(if (isRoasters) 132.dp else 116.dp).height(54.dp),
                color = BeanLogNavButtonSurface,
                contentColor = BeanLogNavButtonText,
                shape = MaterialTheme.shapes.large,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isRoasters) {
                        BeanActionIcon(
                            BeanIconAction.BEAN,
                            "My Beans",
                            modifier = Modifier.size(23.dp),
                            color = BeanLogNavButtonText
                        )
                    } else {
                        Icon(Icons.Default.Storefront, contentDescription = "Roasters", modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                }
            }
            if (onAdd != null) {
                Surface(
                    onClick = onAdd,
                    modifier = Modifier.width(116.dp).height(54.dp),
                    color = BeanLogNavButtonSurface,
                    contentColor = BeanLogNavButtonText,
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text("Add bean", style = MaterialTheme.typography.labelLarge, color = BeanLogNavButtonText)
                        Spacer(Modifier.width(7.dp))
                        Icon(Icons.Default.Add, contentDescription = "Add bean", tint = BeanLogNavButtonText, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}
```
