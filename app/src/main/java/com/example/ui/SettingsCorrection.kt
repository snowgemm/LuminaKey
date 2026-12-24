package com.example.ui

import androidx.compose.runtime.Composable
import com.example.ui.options.OptionCatalog
import com.example.ui.options.OptionTiles
import com.example.ui.options.rememberChoices
import com.example.ui.options.saver
import com.example.viewmodel.LuminaViewModel

@Composable
internal fun TextCorrectionDetailSection(viewModel: LuminaViewModel, focus: String?) {
    ScrollScreen {
        OptionTiles(
            OptionCatalog.of(SettingsGroup.CORRECTION), rememberChoices(viewModel), viewModel.saver(), focus,
            extraMore = { PersonalLearnedWords(viewModel) }
        )
    }
}
