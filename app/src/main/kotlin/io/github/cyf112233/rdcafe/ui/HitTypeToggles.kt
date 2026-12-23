package io.github.cyf112233.rdcafe.ui

import io.github.cyf112233.rdcafe.R
import io.github.cyf112233.rdcafe.ui.viewmodel.LevelEditForm

internal data class HitTypeToggle(
    val labelRes: Int,
    val get: (LevelEditForm) -> Boolean,
    val set: (LevelEditForm, Boolean) -> LevelEditForm,
)

internal val hitTypeToggles = listOf(
    HitTypeToggle(R.string.hit_type_classics, { it.hasClassics }, { form, value -> form.copy(hasClassics = value) }),
    HitTypeToggle(R.string.hit_type_oneshots, { it.hasOneshots }, { form, value -> form.copy(hasOneshots = value) }),
    HitTypeToggle(R.string.hit_type_squareshots, { it.hasSquareshots }, { form, value -> form.copy(hasSquareshots = value) }),
    HitTypeToggle(R.string.hit_type_freezeshots, { it.hasFreezeshots }, { form, value -> form.copy(hasFreezeshots = value) }),
    HitTypeToggle(R.string.hit_type_burnshots, { it.hasBurnshots }, { form, value -> form.copy(hasBurnshots = value) }),
    HitTypeToggle(R.string.hit_type_holdshots, { it.hasHoldshots }, { form, value -> form.copy(hasHoldshots = value) }),
    HitTypeToggle(R.string.hit_type_triangleshots, { it.hasTriangleshots }, { form, value -> form.copy(hasTriangleshots = value) }),
    HitTypeToggle(R.string.hit_type_skipshots, { it.hasSkipshots }, { form, value -> form.copy(hasSkipshots = value) }),
    HitTypeToggle(R.string.hit_type_subdivs, { it.hasSubdivs }, { form, value -> form.copy(hasSubdivs = value) }),
    HitTypeToggle(R.string.hit_type_synco, { it.hasSynco }, { form, value -> form.copy(hasSynco = value) }),
    HitTypeToggle(R.string.hit_type_freetimes, { it.hasFreetimes }, { form, value -> form.copy(hasFreetimes = value) }),
    HitTypeToggle(R.string.hit_type_holds, { it.hasHolds }, { form, value -> form.copy(hasHolds = value) }),
    HitTypeToggle(R.string.hit_type_window_dance, { it.hasWindowDance }, { form, value -> form.copy(hasWindowDance = value) }),
    HitTypeToggle(R.string.hit_type_rdcode, { it.hasRdcode }, { form, value -> form.copy(hasRdcode = value) }),
    HitTypeToggle(R.string.hit_type_cpu_rows, { it.hasCpuRows }, { form, value -> form.copy(hasCpuRows = value) }),
)
