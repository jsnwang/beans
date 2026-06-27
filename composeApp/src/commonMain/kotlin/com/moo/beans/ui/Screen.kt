package com.moo.beans.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.moo.beans.data.ReceiptSource

/** A top-level destination shown as a tab in the bottom navigation bar. */
sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    data object Calculator : Screen("calculator", "Calculator", Icons.Filled.Calculate)
    data object People : Screen("people", "People", Icons.Filled.Group)
    data object Receipts : Screen("receipts", "Receipts", Icons.AutoMirrored.Filled.ReceiptLong)
    data object Settings : Screen("settings", "Settings", Icons.Filled.Settings)

    companion object {
        /** Root route for the tabbed main experience. */
        const val MAIN_ROUTE = "main"

        /** Settings drill-down sub-routes (nested under the Settings tab). */
        const val SETTINGS_TAX_TIP_ROUTE = "settings/tax_tip"
        const val SETTINGS_TIP_RANGE_ROUTE = "settings/tip"
        const val SETTINGS_SPLIT_RULES_ROUTE = "settings/split_rules"
        const val SETTINGS_PRO_ROUTE = "settings/pro"
        const val SETTINGS_SUPPORT_ROUTE = "settings/support"

        /** Route used to launch the wizard for a new receipt (optional receiptId omitted). */
        const val WIZARD_ROUTE = "wizard"

        /** Optional arg carrying the id of a receipt being edited (null = new receipt). */
        const val WIZARD_RECEIPT_ID_ARG = "receiptId"

        /** Optional arg seeding the receipt source (Scan/Manual) chosen from the + sheet. */
        const val WIZARD_SOURCE_ARG = "source"

        /** Optional one-shot flag ("true"): the Items step auto-opens the photo picker on entry. */
        const val WIZARD_IMPORT_ARG = "import"

        /** Destination/route pattern of the wizard nested graph (matches new + edit launches). */
        const val WIZARD_ROUTE_PATTERN = "wizard?receiptId={receiptId}&source={source}&import={import}"

        /** Launch route that re-opens the wizard pre-filled to edit an existing receipt. */
        fun wizardEditRoute(receiptId: String): String = "wizard?receiptId=$receiptId"

        /** Launch route for a new receipt with the source picked from the + sheet. */
        fun wizardRoute(source: ReceiptSource): String = "wizard?source=${source.name}"

        /**
         * Launch route for a new receipt imported from the photo library. Lands on the Items step,
         * which auto-opens the system picker and scans inline — no dedicated import page.
         */
        fun wizardImportRoute(): String = "wizard?source=${ReceiptSource.Scan.name}&import=true"

        const val WIZARD_PEOPLE_ROUTE = "wizard/people"
        const val WIZARD_PAYER_ROUTE = "wizard/payer"
        const val WIZARD_ITEMS_ROUTE = "wizard/items"
        const val WIZARD_TIP_ROUTE = "wizard/tip"
        const val WIZARD_TAX_ROUTE = "wizard/tax"
        const val WIZARD_ASSIGN_ROUTE = "wizard/assign"
        const val WIZARD_TOTALS_ROUTE = "wizard/totals"

        /** Full-screen camera capture — sibling of the wizard graph, not nested. */
        const val WIZARD_CAMERA_ROUTE = "wizard_camera"

        /** Tip calculator launched from the Tip step — sibling of the wizard graph. */
        const val WIZARD_TIP_CALC_ROUTE = "wizard_tip_calc"
    }
}
