/*
 * GameSystem.kt
 *
 * Copyright (C) 2017 Retrograde Project
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.swordfish.lemuroid.lib.library

import androidx.annotation.StringRes
import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.core.CoreVariable
import java.util.Locale
import kotlin.time.Duration.Companion.seconds

data class GameSystem(
    val id: SystemID,
    val libretroFullName: String,
    @StringRes
    val titleResId: Int,
    @StringRes
    val shortTitleResId: Int,
    val systemCoreConfigs: List<SystemCoreConfig>,
    val uniqueExtensions: List<String>,
    val scanOptions: ScanOptions = ScanOptions(),
    val supportedExtensions: List<String> = uniqueExtensions,
    val hasMultiDiskSupport: Boolean = false,
    val fastForwardSupport: Boolean = true,
    val hasTouchScreen: Boolean = false,
) {
    companion object {
        private val SYSTEMS =
            listOf(
                GameSystem(
                    SystemID.ATARI2600,
                    "Atari - 2600",
                    R.string.game_system_title_atari2600,
                    R.string.game_system_abbr_atari2600,
                    listOf(
                        SystemCoreConfig(
                            coreID = CoreID.STELLA,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "stella_filter",
                                        R.string.setting_stella_filter,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_stella_filter_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "composite",
                                                R.string.value_stella_filter_composite,
                                            ),
                                            ExposedSetting.Value(
                                                "s-video",
                                                R.string.value_stella_filter_svideo,
                                            ),
                                            ExposedSetting.Value("rgb", R.string.value_stella_filter_rgb),
                                            ExposedSetting.Value(
                                                "badly adjusted",
                                                R.string.value_stella_filter_badlyadjusted,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "stella_crop_hoverscan",
                                        R.string.setting_stella_crop_hoverscan,
                                    ),
                                ),
                            defaultSettings = listOf(CoreVariable("stella_crop_hoverscan", "enabled")),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.ATARI_2600),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("a26"),
                ),
                GameSystem(
                    SystemID.NES,
                    "Nintendo - Nintendo Entertainment System",
                    R.string.game_system_title_nes,
                    R.string.game_system_abbr_nes,
                    listOf(
                        SystemCoreConfig(
                            CoreID.FCEUMM,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "fceumm_overscan_h",
                                        R.string.setting_fceumm_overscan_h,
                                    ),
                                    ExposedSetting(
                                        "fceumm_overscan_v",
                                        R.string.setting_fceumm_overscan_v,
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "fceumm_nospritelimit",
                                        R.string.setting_fceumm_nospritelimit,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("fceumm_overscan_h", "enabled"),
                                    CoreVariable("fceumm_overscan_v", "enabled"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.NES),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("nes"),
                ),
                GameSystem(
                    SystemID.SNES,
                    "Nintendo - Super Nintendo Entertainment System",
                    R.string.game_system_title_snes,
                    R.string.game_system_abbr_snes,
                    listOf(
                        SystemCoreConfig(
                            CoreID.SNES9X,
                            exposedSettings = listOf(ExposedSetting("snes9x_overscan", R.string.setting_snes9x_overscan)),
                            defaultSettings = listOf(CoreVariable("snes9x_overscan", "auto")),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.SNES),
                                    1 to arrayListOf(ControllerConfigs.SNES),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("smc", "sfc"),
                ),
                GameSystem(
                    SystemID.SMS,
                    "Sega - Master System - Mark III",
                    R.string.game_system_title_sms,
                    R.string.game_system_abbr_sms,
                    listOf(
                        SystemCoreConfig(
                            CoreID.GENESIS_PLUS_GX,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_blargg_ntsc_filter",
                                        R.string.setting_genesis_plus_gx_blargg_ntsc_filter,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "monochrome",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_monochrome,
                                            ),
                                            ExposedSetting.Value(
                                                "composite",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_composite,
                                            ),
                                            ExposedSetting.Value(
                                                "svideo",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_svideo,
                                            ),
                                            ExposedSetting.Value(
                                                "rgb",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_rgb,
                                            ),
                                        ),
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_no_sprite_limit",
                                        R.string.setting_genesis_plus_gx_no_sprite_limit,
                                    ),
                                    ExposedSetting(
                                        "genesis_plus_gx_overscan",
                                        R.string.setting_genesis_plus_gx_overscan,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_genesis_plus_gx_overscan_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "top/bottom",
                                                R.string.value_genesis_plus_gx_overscan_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "left/right",
                                                R.string.value_genesis_plus_gx_overscan_leftright,
                                            ),
                                            ExposedSetting.Value(
                                                "full",
                                                R.string.value_genesis_plus_gx_overscan_full,
                                            ),
                                        ),
                                    ),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.SMS),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("sms"),
                ),
                GameSystem(
                    SystemID.GENESIS,
                    "Sega - Mega Drive - Genesis",
                    R.string.game_system_title_genesis,
                    R.string.game_system_abbr_genesis,
                    listOf(
                        SystemCoreConfig(
                            CoreID.GENESIS_PLUS_GX,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_blargg_ntsc_filter",
                                        R.string.setting_genesis_plus_gx_blargg_ntsc_filter,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "monochrome",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_monochrome,
                                            ),
                                            ExposedSetting.Value(
                                                "composite",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_composite,
                                            ),
                                            ExposedSetting.Value(
                                                "svideo",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_svideo,
                                            ),
                                            ExposedSetting.Value(
                                                "rgb",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_rgb,
                                            ),
                                        ),
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_no_sprite_limit",
                                        R.string.setting_genesis_plus_gx_no_sprite_limit,
                                    ),
                                    ExposedSetting(
                                        "genesis_plus_gx_overscan",
                                        R.string.setting_genesis_plus_gx_overscan,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_genesis_plus_gx_overscan_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "top/bottom",
                                                R.string.value_genesis_plus_gx_overscan_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "left/right",
                                                R.string.value_genesis_plus_gx_overscan_leftright,
                                            ),
                                            ExposedSetting.Value(
                                                "full",
                                                R.string.value_genesis_plus_gx_overscan_full,
                                            ),
                                        ),
                                    ),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                    1 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                    2 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                    3 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gen", "smd", "md"),
                ),
                GameSystem(
                    SystemID.SEGACD,
                    "Sega - Mega-CD - Sega CD",
                    R.string.game_system_title_scd,
                    R.string.game_system_abbr_scd,
                    listOf(
                        SystemCoreConfig(
                            CoreID.GENESIS_PLUS_GX,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_blargg_ntsc_filter",
                                        R.string.setting_genesis_plus_gx_blargg_ntsc_filter,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "monochrome",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_monochrome,
                                            ),
                                            ExposedSetting.Value(
                                                "composite",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_composite,
                                            ),
                                            ExposedSetting.Value(
                                                "svideo",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_svideo,
                                            ),
                                            ExposedSetting.Value(
                                                "rgb",
                                                R.string.value_genesis_plus_gx_blargg_ntsc_filter_rgb,
                                            ),
                                        ),
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_no_sprite_limit",
                                        R.string.setting_genesis_plus_gx_no_sprite_limit,
                                    ),
                                    ExposedSetting(
                                        "genesis_plus_gx_overscan",
                                        R.string.setting_genesis_plus_gx_overscan,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_genesis_plus_gx_overscan_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "top/bottom",
                                                R.string.value_genesis_plus_gx_overscan_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "left/right",
                                                R.string.value_genesis_plus_gx_overscan_leftright,
                                            ),
                                            ExposedSetting.Value(
                                                "full",
                                                R.string.value_genesis_plus_gx_overscan_full,
                                            ),
                                        ),
                                    ),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                    1 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                    2 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                    3 to
                                        arrayListOf(
                                            ControllerConfigs.GENESIS_3,
                                            ControllerConfigs.GENESIS_6,
                                        ),
                                ),
                            regionalBIOSFiles =
                                mapOf(
                                    "Europe" to "bios_CD_E.bin",
                                    "Japan" to "bios_CD_J.bin",
                                    "USA" to "bios_CD_U.bin",
                                ),
                        ),
                    ),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndSupportedExtensions = true,
                            scanBySimilarSerial = true,
                        ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("cue", "iso", "chd"),
                ),
                GameSystem(
                    SystemID.GG,
                    "Sega - Game Gear",
                    R.string.game_system_title_gg,
                    R.string.game_system_abbr_gg,
                    listOf(
                        SystemCoreConfig(
                            CoreID.GENESIS_PLUS_GX,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_lcd_filter",
                                        R.string.setting_genesis_plus_gx_lcd_filter,
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "genesis_plus_gx_no_sprite_limit",
                                        R.string.setting_genesis_plus_gx_no_sprite_limit,
                                    ),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.GG),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gg"),
                ),
                GameSystem(
                    SystemID.GB,
                    "Nintendo - Game Boy",
                    R.string.game_system_title_gb,
                    R.string.game_system_abbr_gb,
                    listOf(
                        SystemCoreConfig(
                            CoreID.GAMBATTE,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "gambatte_gb_colorization",
                                        R.string.setting_gambatte_gb_colorization,
                                    ),
                                    ExposedSetting(
                                        "gambatte_gb_internal_palette",
                                        R.string.setting_gambatte_gb_internal_palette,
                                    ),
                                    ExposedSetting(
                                        "gambatte_mix_frames",
                                        R.string.setting_gambatte_mix_frames,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_gambatte_mix_frames_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "mix",
                                                R.string.value_gambatte_mix_frames_mix,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting",
                                                R.string.value_gambatte_mix_frames_lcd_ghosting,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting_fast",
                                                R.string.value_gambatte_mix_frames_lcd_ghosting_fast,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "gambatte_dark_filter_level",
                                        R.string.setting_gambatte_dark_filter_level,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("gambatte_gb_colorization", "internal"),
                                    CoreVariable("gambatte_gb_internal_palette", "GB - Pocket"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.GB),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gb"),
                ),
                GameSystem(
                    SystemID.GBC,
                    "Nintendo - Game Boy Color",
                    R.string.game_system_title_gbc,
                    R.string.game_system_abbr_gbc,
                    listOf(
                        SystemCoreConfig(
                            CoreID.GAMBATTE,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "gambatte_mix_frames",
                                        R.string.setting_gambatte_mix_frames,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_gambatte_mix_frames_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "mix",
                                                R.string.value_gambatte_mix_frames_mix,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting",
                                                R.string.value_gambatte_mix_frames_lcd_ghosting,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting_fast",
                                                R.string.value_gambatte_mix_frames_lcd_ghosting_fast,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "gambatte_gbc_color_correction",
                                        R.string.setting_gambatte_gbc_color_correction,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_gambatte_gbc_color_correction_disabled,
                                            ),
                                            ExposedSetting.Value(
                                                "always",
                                                R.string.value_gambatte_gbc_color_correction_always,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "gambatte_dark_filter_level",
                                        R.string.setting_gambatte_dark_filter_level,
                                    ),
                                ),
                            rumbleSupported = true,
                            defaultSettings =
                                listOf(
                                    CoreVariable("gambatte_gbc_color_correction", "disabled"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.GB),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gbc"),
                ),
                GameSystem(
                    SystemID.GBA,
                    "Nintendo - Game Boy Advance",
                    R.string.game_system_title_gba,
                    R.string.game_system_abbr_gba,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MGBA,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "mgba_solar_sensor_level",
                                        R.string.setting_mgba_solar_sensor_level,
                                    ),
                                    ExposedSetting(
                                        "mgba_interframe_blending",
                                        R.string.setting_mgba_interframe_blending,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "OFF",
                                                R.string.value_mgba_interframe_blending_off,
                                            ),
                                            ExposedSetting.Value(
                                                "mix",
                                                R.string.value_mgba_interframe_blending_mix,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting",
                                                R.string.value_mgba_interframe_blending_lcd_ghosting,
                                            ),
                                            ExposedSetting.Value(
                                                "lcd_ghosting_fast",
                                                R.string.value_mgba_interframe_blending_lcd_ghosting_fast,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mgba_frameskip",
                                        R.string.setting_mgba_frameskip,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "disabled",
                                                R.string.value_mgba_frameskip_disabled,
                                            ),
                                            ExposedSetting.Value("auto", R.string.value_mgba_frameskip_auto),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mgba_color_correction",
                                        R.string.setting_mgba_color_correction,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "OFF",
                                                R.string.value_mgba_color_correction_off,
                                            ),
                                            ExposedSetting.Value(
                                                "GBA",
                                                R.string.value_mgba_color_correction_gba,
                                            ),
                                        ),
                                    ),
                                ),
                            rumbleSupported = true,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.GBA),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gba"),
                ),
                GameSystem(
                    SystemID.N64,
                    "Nintendo - Nintendo 64",
                    R.string.game_system_title_n64,
                    R.string.game_system_abbr_n64,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MUPEN64_PLUS_NEXT,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "mupen64plus-43screensize",
                                        R.string.setting_mupen64plus_43screensize,
                                    ),
                                    ExposedSetting(
                                        "mupen64plus-cpucore",
                                        R.string.setting_mupen64plus_cpucore,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "dynamic_recompiler",
                                                R.string.value_mupen64plus_cpucore_dynamicrecompiler,
                                            ),
                                            ExposedSetting.Value(
                                                "pure_interpreter",
                                                R.string.value_mupen64plus_cpucore_pureinterpreter,
                                            ),
                                            ExposedSetting.Value(
                                                "cached_interpreter",
                                                R.string.value_mupen64plus_cpucore_cachedinterpreter,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mupen64plus-BilinearMode",
                                        R.string.setting_mupen64plus_BilinearMode,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "standard",
                                                R.string.value_mupen64plus_bilinearmode_standard,
                                            ),
                                            ExposedSetting.Value(
                                                "3point",
                                                R.string.value_mupen64plus_bilinearmode_3point,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mupen64plus-pak1",
                                        R.string.setting_mupen64plus_pak1,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "memory",
                                                R.string.value_mupen64plus_mupen64plus_pak1_memory,
                                            ),
                                            ExposedSetting.Value(
                                                "rumble",
                                                R.string.value_mupen64plus_mupen64plus_pak1_rumble,
                                            ),
                                            ExposedSetting.Value(
                                                "none",
                                                R.string.value_mupen64plus_mupen64plus_pak1_none,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "mupen64plus-pak2",
                                        R.string.setting_mupen64plus_pak2,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "none",
                                                R.string.value_mupen64plus_mupen64plus_pak2_none,
                                            ),
                                            ExposedSetting.Value(
                                                "rumble",
                                                R.string.value_mupen64plus_mupen64plus_pak2_rumble,
                                            ),
                                        ),
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("mupen64plus-43screensize", "320x240"),
                                    CoreVariable("mupen64plus-EnableFragmentDepthWrite", "True"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.N64),
                                ),
                            rumbleSupported = true,
                        ),
                    ),
                    uniqueExtensions = listOf("n64", "z64"),
                ),
                GameSystem(
                    SystemID.PSX,
                    "Sony - PlayStation",
                    R.string.game_system_title_psx,
                    R.string.game_system_abbr_psx,
                    listOf(
                        SystemCoreConfig(
                            CoreID.PCSX_REARMED,
                            controllerConfigs =
                                hashMapOf(
                                    0 to
                                        arrayListOf(
                                            ControllerConfigs.PSX_STANDARD,
                                            ControllerConfigs.PSX_DUALSHOCK,
                                        ),
                                    1 to
                                        arrayListOf(
                                            ControllerConfigs.PSX_STANDARD,
                                            ControllerConfigs.PSX_DUALSHOCK,
                                        ),
                                    2 to
                                        arrayListOf(
                                            ControllerConfigs.PSX_STANDARD,
                                            ControllerConfigs.PSX_DUALSHOCK,
                                        ),
                                    3 to
                                        arrayListOf(
                                            ControllerConfigs.PSX_STANDARD,
                                            ControllerConfigs.PSX_DUALSHOCK,
                                        ),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "pcsx_rearmed_frameskip",
                                        R.string.setting_pcsx_rearmed_frameskip,
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "pcsx_rearmed_drc",
                                        R.string.setting_pcsx_rearmed_drc,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    // Cartridge: recompilador ligado, como no RetroArch (o Lemuroid desligou em 2020,
                                    // antes do recompilador arm64 próprio do núcleo). Dá para desligar no menu do jogo.
                                    CoreVariable("pcsx_rearmed_drc", "enabled"),
                                ),
                            rumbleSupported = true,
                            supportsLibretroVFS = true,
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("iso", "pbp", "chd", "cue", "m3u"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                    hasMultiDiskSupport = true,
                ),
                GameSystem(
                    SystemID.PS2,
                    "Sony - PlayStation 2",
                    R.string.game_system_title_ps2,
                    R.string.game_system_abbr_ps2,
                    listOf(
                        SystemCoreConfig(
                            CoreID.ARMSX2,
                            exposedSettings =
                                listOf(
                                    ExposedSetting("armsx2_upscale", R.string.setting_armsx2_upscale),
                                    ExposedSetting("armsx2_blending_accuracy", R.string.setting_armsx2_blending_accuracy),
                                ),
                            controllerConfigs = hashMapOf(
                                0 to arrayListOf(ControllerConfigs.PSX_DUALSHOCK),
                            ),
                            defaultSettings = listOf(
                                CoreVariable("armsx2_renderer", "OpenGL"),
                                CoreVariable("armsx2_aspect_ratio", "Stretch"),
                            ),
                            requiredBIOS =
                                listOf(
                                    BiosRequirement(
                                        listOf(
                                            "pcsx2/bios/scph39001.bin",
                                            "pcsx2/bios/SCPH30004R.bin",
                                            "pcsx2/bios/ps2-0200j-20040614.bin",
                                            "pcsx2/bios/ps2-0230a-20080220.bin",
                                            "pcsx2/bios/ps2-0230e-20080220.bin",
                                            "pcsx2/bios/ps2-0230j-20080220.bin",
                                        ),
                                    ),
                                ),
                            supportedOnlyArchitectures = setOf("arm64-v8a"),
                            supportsLibretroVFS = true,
                            initialStateLoadDelay = 1.seconds,
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("iso", "chd", "cso", "cue", "m3u"),
                    scanOptions = ScanOptions(
                        scanByFileName = false,
                        scanByUniqueExtension = false,
                        scanByPathAndSupportedExtensions = true,
                    ),
                    hasMultiDiskSupport = true,
                    fastForwardSupport = false,
                ),
                GameSystem(
                    SystemID.GCN,
                    "Nintendo - GameCube",
                    R.string.game_system_title_gcn,
                    R.string.game_system_abbr_gcn,
                    listOf(
                        SystemCoreConfig(
                            CoreID.DOLPHIN,
                            exposedSettings =
                                listOf(
                                    ExposedSetting("dolphin_efb_scale", R.string.setting_dolphin_efb_scale),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.GCN),
                                    1 to arrayListOf(ControllerConfigs.GCN),
                                    2 to arrayListOf(ControllerConfigs.GCN),
                                    3 to arrayListOf(ControllerConfigs.GCN),
                                ),
                            supportsLibretroVFS = true,
                            supportedOnlyArchitectures = setOf("arm64-v8a"),
                            defaultSettings =
                                listOf(
                                    CoreVariable("dolphin_main_cpu_thread", "disabled"),
                                    CoreVariable("dolphin_crop_overscan", "enabled"),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("gcm"),
                    // Cartridge (spec 0012): "dol" e "elf" (homebrew), só pela pasta "gcn".
                    supportedExtensions = listOf("gcm", "iso", "gcz", "rvz", "m3u", "dol", "elf"),
                    scanOptions =
                        ScanOptions(
                            scanByUniqueExtension = true,
                            scanByPathAndSupportedExtensions = true,
                        ),
                    fastForwardSupport = false,
                ),
                GameSystem(
                    SystemID.PSP,
                    "Sony - PlayStation Portable",
                    R.string.game_system_title_psp,
                    R.string.game_system_abbr_psp,
                    listOf(
                        SystemCoreConfig(
                            CoreID.PPSSPP,
                            defaultSettings =
                                listOf(
                                    CoreVariable("ppsspp_frame_duplication", "enabled"),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "ppsspp_auto_frameskip",
                                        R.string.setting_ppsspp_auto_frameskip,
                                    ),
                                    ExposedSetting(
                                        "ppsspp_frameskip",
                                        R.string.setting_mgba_frameskip,
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "ppsspp_cpu_core",
                                        R.string.setting_ppsspp_cpu_core,
                                        arrayListOf(
                                            ExposedSetting.Value("JIT", R.string.value_ppsspp_cpu_core_jit),
                                            ExposedSetting.Value(
                                                "IR JIT",
                                                R.string.value_ppsspp_cpu_core_irjit,
                                            ),
                                            ExposedSetting.Value(
                                                "Interpreter",
                                                R.string.value_ppsspp_cpu_core_interpreter,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "ppsspp_internal_resolution",
                                        R.string.setting_ppsspp_internal_resolution,
                                    ),
                                    ExposedSetting(
                                        "ppsspp_texture_scaling_level",
                                        R.string.setting_ppsspp_texture_scaling_level,
                                    ),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.PSP),
                                ),
                            supportsLibretroVFS = true,
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("iso", "cso", "pbp"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                ),
                GameSystem(
                    SystemID.FBNEO,
                    "FBNeo - Arcade Games",
                    R.string.game_system_title_arcade_fbneo,
                    R.string.game_system_abbr_arcade_fbneo,
                    listOf(
                        SystemCoreConfig(
                            CoreID.FBNEO,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "fbneo-frameskip",
                                        R.string.setting_fbneo_frameskip,
                                    ),
                                    ExposedSetting(
                                        "fbneo-cpu-speed-adjust",
                                        R.string.setting_fbneo_cpu_speed_adjust,
                                    ),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.FB_NEO_4, ControllerConfigs.FB_NEO_6),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("zip"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndFileName = true,
                            scanByPathAndSupportedExtensions = false,
                        ),
                ),
                GameSystem(
                    SystemID.MAME2003PLUS,
                    "MAME 2003-Plus",
                    R.string.game_system_title_arcade_mame2003_plus,
                    R.string.game_system_abbr_arcade_mame2003_plus,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MAME2003PLUS,
                            statesSupported = false,
                            controllerConfigs =
                                hashMapOf(
                                    0 to
                                        arrayListOf(
                                            ControllerConfigs.MAME_2003_4,
                                            ControllerConfigs.MAME_2003_6,
                                        ),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("zip"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndFileName = true,
                            scanByPathAndSupportedExtensions = false,
                        ),
                ),
                GameSystem(
                    SystemID.NDS,
                    "Nintendo - Nintendo DS",
                    R.string.game_system_title_nds,
                    R.string.game_system_abbr_nds,
                    listOf(
                        SystemCoreConfig(
                            CoreID.DESMUME,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "desmume_screens_layout",
                                        R.string.setting_desmume_screens_layout,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "top/bottom",
                                                R.string.value_desmume_screens_layout_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "left/right",
                                                R.string.value_desmume_screens_layout_leftright,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "desmume_frameskip",
                                        R.string.setting_desmume_frameskip,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("desmume_pointer_type", "touch"),
                                    CoreVariable("desmume_frameskip", "1"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.DESMUME),
                                ),
                        ),
                        SystemCoreConfig(
                            CoreID.MELONDS,
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "melonds_screen_layout1",
                                        R.string.setting_melonds_screen_layout,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "top-bottom",
                                                R.string.value_melonds_screen_layout_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "left-right",
                                                R.string.value_melonds_screen_layout_leftright,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "melonds_mic_input",
                                        R.string.setting_melonds_mic_input,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "microphone",
                                                R.string.value_melonds_mic_input_microphone,
                                            ),
                                            ExposedSetting.Value(
                                                "blow",
                                                R.string.value_melonds_mic_input_blow,
                                            ),
                                        ),
                                    ),
                                ),
                            exposedAdvancedSettings =
                                listOf(
                                    ExposedSetting(
                                        "melonds_threaded_renderer",
                                        R.string.setting_melonds_threaded_renderer,
                                    ),
                                    ExposedSetting(
                                        "melonds_jit_enable",
                                        R.string.setting_melonds_jit_enable,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("melonds_number_of_screen_layouts", "1"),
                                    CoreVariable("melonds_touch_mode", "Touch"),
                                    CoreVariable("melonds_threaded_renderer", "enabled"),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.MELONDS),
                                ),
                            statesVersion = 2,
                            supportsMicrophone = true,
                        ),
                    ),
                    uniqueExtensions = listOf("nds"),
                    hasTouchScreen = true,
                ),
                GameSystem(
                    SystemID.ATARI7800,
                    "Atari - 7800",
                    R.string.game_system_title_atari7800,
                    R.string.game_system_abbr_atari7800,
                    listOf(
                        SystemCoreConfig(
                            CoreID.PROSYSTEM,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.ATARI7800),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("a78"),
                    supportedExtensions = listOf("bin"),
                ),
                GameSystem(
                    SystemID.LYNX,
                    "Atari - Lynx",
                    R.string.game_system_title_lynx,
                    R.string.game_system_abbr_lynx,
                    listOf(
                        SystemCoreConfig(
                            CoreID.HANDY,
                            requiredBIOS =
                                listOf(
                                    BiosRequirement(listOf("lynxboot.img")),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.LYNX),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "handy_rot",
                                        R.string.setting_handy_rot,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "None",
                                                R.string.value_handy_rot_none,
                                            ),
                                            ExposedSetting.Value(
                                                "90",
                                                R.string.value_handy_rot_90,
                                            ),
                                            ExposedSetting.Value(
                                                "270",
                                                R.string.value_handy_rot_270,
                                            ),
                                        ),
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("handy_rot", "None"),
                                    CoreVariable("handy_refresh_rate", "60"),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("lnx"),
                ),
                GameSystem(
                    SystemID.PC_ENGINE,
                    "NEC - PC Engine - TurboGrafx 16",
                    R.string.game_system_title_pce,
                    R.string.game_system_abbr_pce,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MEDNAFEN_PCE_FAST,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.PCE),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("pce"),
                    supportedExtensions = listOf("bin"),
                ),
                GameSystem(
                    SystemID.NGP,
                    "SNK - Neo Geo Pocket",
                    R.string.game_system_title_ngp,
                    R.string.game_system_abbr_ngp,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MEDNAFEN_NGP,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.NGP),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("ngp"),
                ),
                GameSystem(
                    SystemID.NGC,
                    "SNK - Neo Geo Pocket Color",
                    R.string.game_system_title_ngc,
                    R.string.game_system_abbr_ngc,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MEDNAFEN_NGP,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.NGP),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("ngc"),
                ),
                GameSystem(
                    SystemID.WS,
                    "Bandai - WonderSwan",
                    R.string.game_system_title_ws,
                    R.string.game_system_abbr_ws,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MEDNAFEN_WSWAN,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.WS_LANDSCAPE, ControllerConfigs.WS_PORTRAIT),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "wswan_rotate_display",
                                        R.string.setting_wswan_rotate_display,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "landscape",
                                                R.string.value_wswan_rotate_display_landscape,
                                            ),
                                            ExposedSetting.Value(
                                                "portrait",
                                                R.string.value_wswan_rotate_display_portrait,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "wswan_mono_palette",
                                        R.string.setting_wswan_mono_palette,
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("wswan_rotate_display", "landscape"),
                                    CoreVariable("wswan_mono_palette", "wonderswan"),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("ws"),
                ),
                GameSystem(
                    SystemID.WSC,
                    "Bandai - WonderSwan Color",
                    R.string.game_system_title_wsc,
                    R.string.game_system_abbr_wsc,
                    listOf(
                        SystemCoreConfig(
                            CoreID.MEDNAFEN_WSWAN,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.WS_LANDSCAPE, ControllerConfigs.WS_PORTRAIT),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "wswan_rotate_display",
                                        R.string.setting_wswan_rotate_display,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "landscape",
                                                R.string.value_wswan_rotate_display_landscape,
                                            ),
                                            ExposedSetting.Value(
                                                "portrait",
                                                R.string.value_wswan_rotate_display_portrait,
                                            ),
                                        ),
                                    ),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("wswan_rotate_display", "landscape"),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("wsc"),
                ),
                GameSystem(
                    SystemID.DOS,
                    "DOS",
                    R.string.game_system_title_dos,
                    R.string.game_system_abbr_dos,
                    listOf(
                        SystemCoreConfig(
                            CoreID.DOSBOX_PURE,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.DOS_AUTO),
                                ),
                            statesSupported = false,
                        ),
                    ),
                    fastForwardSupport = false,
                    uniqueExtensions = listOf("dosz"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = true,
                            scanByPathAndFileName = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                ),
                GameSystem(
                    SystemID.NINTENDO_3DS,
                    "Nintendo - Nintendo 3DS",
                    R.string.game_system_title_3ds,
                    R.string.game_system_abbr_3ds,
                    listOf(
                        SystemCoreConfig(
                            CoreID.CITRA,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.NINTENDO_3DS),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("citra_use_acc_mul", "disabled"),
                                    CoreVariable("citra_touch_touchscreen", "enabled"),
                                    CoreVariable("citra_mouse_touchscreen", "disabled"),
                                    CoreVariable("citra_render_touchscreen", "disabled"),
                                    CoreVariable("citra_use_hw_shader_cache", "disabled"),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "citra_layout_option",
                                        R.string.setting_citra_layout_option,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "Default Top-Bottom Screen",
                                                R.string.value_citra_layout_option_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "Side by Side",
                                                R.string.value_citra_layout_option_sidebyside,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "citra_resolution_factor",
                                        R.string.setting_citra_resolution_factor,
                                    ),
                                    ExposedSetting(
                                        "citra_use_acc_mul",
                                        R.string.setting_citra_use_acc_mul,
                                    ),
                                    ExposedSetting(
                                        "citra_use_acc_geo_shaders",
                                        R.string.setting_citra_use_acc_geo_shaders,
                                    ),
                                ),
                            statesSupported = false,
                            supportsLibretroVFS = true,
                            supportedOnlyArchitectures = setOf("arm64-v8a"),
                        ),
                        SystemCoreConfig(
                            CoreID.AZAHAR,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.NINTENDO_3DS),
                                ),
                            defaultSettings =
                                listOf(
                                    CoreVariable("citra_graphics_api", "OpenGL"),
                                    CoreVariable("citra_enable_touch_touchscreen", "enabled"),
                                    CoreVariable("citra_enable_mouse_touchscreen", "disabled"),
                                ),
                            exposedSettings =
                                listOf(
                                    ExposedSetting(
                                        "citra_layout_option",
                                        R.string.setting_citra_layout_option,
                                        arrayListOf(
                                            ExposedSetting.Value(
                                                "default",
                                                R.string.value_citra_layout_option_topbottom,
                                            ),
                                            ExposedSetting.Value(
                                                "side_by_side",
                                                R.string.value_citra_layout_option_sidebyside,
                                            ),
                                        ),
                                    ),
                                    ExposedSetting(
                                        "citra_resolution_factor",
                                        R.string.setting_citra_resolution_factor,
                                    ),
                                    ExposedSetting(
                                        "citra_shaders_accurate_mul",
                                        R.string.setting_citra_use_acc_mul,
                                    ),
                                ),
                            supportsLibretroVFS = true,
                            supportedOnlyArchitectures = setOf("arm64-v8a"),
                        ),
                    ),
                    uniqueExtensions = listOf("3ds"),
                    hasTouchScreen = true,
                ),
                // Cartridge (spec 0007): console de fantasia TIC-80, núcleo libretro oficial (MIT).
                GameSystem(
                    SystemID.TIC80,
                    "TIC-80",
                    R.string.game_system_title_tic80,
                    R.string.game_system_abbr_tic80,
                    listOf(
                        SystemCoreConfig(
                            CoreID.TIC80,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.SNES),
                                ),
                            // Só há .so destas ABIs em cartridge-cores.
                            supportedOnlyArchitectures = setOf("arm64-v8a", "x86_64"),
                        ),
                    ),
                    uniqueExtensions = listOf("tic"),
                ),
                // Cartridge (spec 0007): formato PICO-8 pelo núcleo livre fake08 (MIT); nada da Lexaloffle.
                GameSystem(
                    SystemID.PICO8,
                    "PICO-8",
                    R.string.game_system_title_pico8,
                    R.string.game_system_abbr_pico8,
                    listOf(
                        SystemCoreConfig(
                            CoreID.FAKE08,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(ControllerConfigs.NES),
                                ),
                            // Só há .so destas ABIs em cartridge-cores.
                            supportedOnlyArchitectures = setOf("arm64-v8a", "x86_64"),
                        ),
                    ),
                    uniqueExtensions = listOf("p8", "p8.png"),
                ),
                // Cartridge (spec 0010): Yabause (padrão, abre sem BIOS, lento) e YabaSanshiro (rápido, exige a BIOS da pessoa).
                GameSystem(
                    SystemID.SATURN,
                    "Sega - Saturn",
                    R.string.game_system_title_saturn,
                    R.string.game_system_abbr_saturn,
                    listOf(
                        SystemCoreConfig(
                            CoreID.YABAUSE,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(SaturnControllerConfigs.STANDARD),
                                    1 to arrayListOf(SaturnControllerConfigs.STANDARD),
                                ),
                            supportedOnlyArchitectures = setOf("arm64-v8a", "x86_64"),
                        ),
                        SystemCoreConfig(
                            CoreID.YABASANSHIRO,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(SaturnControllerConfigs.YABASANSHIRO),
                                    1 to arrayListOf(SaturnControllerConfigs.YABASANSHIRO),
                                ),
                            // Sem a BIOS o núcleo fecha o jogo; com isto o app avisa antes de abrir.
                            requiredBIOS = listOf(BiosRequirement(listOf("sega_101.bin", "mpr-17933.bin"))),
                            supportedOnlyArchitectures = setOf("arm64-v8a", "x86_64"),
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    // Sem "bin" (trilha do .cue, como no PS1). Sem "ccd"/"mds": pela pasta do Android o app
                    // copia só esse arquivo, sem o .img/.mdf ao lado, e o jogo não abriria.
                    supportedExtensions = listOf("cue", "chd", "m3u", "iso"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndFileName = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                    hasMultiDiskSupport = true,
                ),
                // Cartridge (spec 0012): o mesmo Dolphin do GameCube (só arm64 no APK).
                GameSystem(
                    SystemID.WII,
                    "Nintendo - Wii",
                    R.string.game_system_title_wii,
                    R.string.game_system_abbr_wii,
                    listOf(
                        SystemCoreConfig(
                            CoreID.DOLPHIN,
                            exposedSettings =
                                listOf(
                                    ExposedSetting("dolphin_efb_scale", R.string.setting_dolphin_efb_scale),
                                ),
                            controllerConfigs =
                                hashMapOf(
                                    0 to WiiControllerConfigs.ALL,
                                    1 to WiiControllerConfigs.ALL,
                                    2 to WiiControllerConfigs.ALL,
                                    3 to WiiControllerConfigs.ALL,
                                ),
                            supportsLibretroVFS = true,
                            supportedOnlyArchitectures = setOf("arm64-v8a"),
                            defaultSettings =
                                listOf(
                                    CoreVariable("dolphin_main_cpu_thread", "disabled"),
                                    CoreVariable("dolphin_crop_overscan", "enabled"),
                                    // Ponteiro pelo analógico direito, relativo: fica onde parou ao soltar.
                                    CoreVariable("dolphin_ir_mode", "0"),
                                ),
                        ),
                    ),
                    uniqueExtensions = listOf("wbfs"),
                    supportedExtensions = listOf("wbfs", "rvz", "iso", "gcz", "ciso", "wia", "dol", "elf", "m3u"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = true,
                            scanByPathAndFileName = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                    fastForwardSupport = false,
                ),
                // Cartridge (spec 0013): Flycast; BIOS opcional (emula a BIOS), a da pessoa vai para system/dc/.
                GameSystem(
                    SystemID.DREAMCAST,
                    "Sega - Dreamcast",
                    R.string.game_system_title_dreamcast,
                    R.string.game_system_abbr_dreamcast,
                    listOf(
                        SystemCoreConfig(
                            CoreID.FLYCAST,
                            controllerConfigs =
                                hashMapOf(
                                    0 to arrayListOf(DreamcastControllerConfigs.PAD),
                                    1 to arrayListOf(DreamcastControllerConfigs.PAD),
                                    2 to arrayListOf(DreamcastControllerConfigs.PAD),
                                    3 to arrayListOf(DreamcastControllerConfigs.PAD),
                                ),
                            supportedOnlyArchitectures = setOf("arm64-v8a", "x86_64"),
                        ),
                    ),
                    // .gdi e .cdi só existem no Dreamcast; .chd e .m3u só contam numa pasta "dc".
                    // As faixas do .gdi entram junto pelo StorageFilesMerger (GdiTracks).
                    uniqueExtensions = listOf("gdi", "cdi"),
                    supportedExtensions = listOf("gdi", "cdi", "chd", "m3u"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = true,
                            scanByPathAndFileName = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                    hasMultiDiskSupport = true,
                ),
                // Cartridge (spec 0014): Jogos Java. .jar é extensão de outros usos, então só conta numa pasta
                // "j2me" ou "java". Abrem na JavaGameActivity (motor do J2ME Loader), não no LibretroDroid.
                GameSystem(
                    SystemID.J2ME,
                    "Java ME",
                    R.string.game_system_title_j2me,
                    R.string.game_system_abbr_j2me,
                    listOf(
                        SystemCoreConfig(
                            CoreID.J2ME,
                            // Sem uso por enquanto: a tela do J2ME Loader tem controles próprios (passo 4 da spec 0014).
                            controllerConfigs = hashMapOf(0 to arrayListOf(ControllerConfigs.NES)),
                        ),
                    ),
                    uniqueExtensions = listOf(),
                    supportedExtensions = listOf("jar"),
                    scanOptions =
                        ScanOptions(
                            scanByFileName = false,
                            scanByUniqueExtension = false,
                            scanByPathAndFileName = false,
                            scanByPathAndSupportedExtensions = true,
                        ),
                    fastForwardSupport = false,
                ),
            )

        private val byIdCache by lazy { mapOf(*SYSTEMS.map { it.id.dbname to it }.toTypedArray()) }
        private val byExtensionCache by lazy {
            val mutableMap = mutableMapOf<String, GameSystem>()
            for (system in SYSTEMS) {
                for (extension in system.uniqueExtensions) {
                    mutableMap[extension.lowercase(Locale.US)] = system
                }
            }
            mutableMap.toMap()
        }

        fun findById(id: String): GameSystem = byIdCache.getValue(id)

        fun all() = SYSTEMS

        fun getSupportedExtensions(): List<String> = SYSTEMS.flatMap { it.supportedExtensions }

        fun findSystemForCore(coreID: CoreID): List<GameSystem> =
            all().filter { system ->
                system.systemCoreConfigs.any {
                    it.coreID == coreID
                }
            }

        fun findByUniqueFileExtension(fileExtension: String): GameSystem? =
            byExtensionCache[fileExtension.lowercase(Locale.US)]

        data class ScanOptions(
            val scanByFileName: Boolean = true,
            val scanByUniqueExtension: Boolean = true,
            val scanByPathAndFileName: Boolean = false,
            val scanByPathAndSupportedExtensions: Boolean = true,
            val scanBySimilarSerial: Boolean = false,
        )
    }
}
