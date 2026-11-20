package com.naury.kinetica.ui

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalInspectionMode

/**
 * Android Studio 미리보기(layoutlib)에서 그리는 중인지. 미리보기는 배경 기록, RenderEffect, AGSL 셰이더, 센서, 창 정보를
 * 제대로 흉내 내지 못해 화면이 비거나 렌더가 실패하므로, 이때는 블러 대신 반투명 대체 색을, 반복 애니메이션 대신 멈춘 첫 프레임을 그린다.
 */
@Composable
@ReadOnlyComposable
internal fun inPreview(): Boolean = LocalInspectionMode.current

/** 글래스가 배경을 블러로 비출 수 있는지. API 31 미만과 Android Studio 미리보기에서는 대체 색을 칠한다. */
internal fun canBlurBackdrop(preview: Boolean): Boolean = !preview && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
