package io.github.toyota32k.kmp.crossboo.di

import org.koin.core.module.Module

// プラットフォーム固有の Settings インスタンスを提供
expect fun settingsModule(): Module