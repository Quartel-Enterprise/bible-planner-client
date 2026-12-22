package com.quare.bibleplanner.core.provider.platform

fun Platform.isApple(): Boolean = this is Platform.Ios || this is Platform.Desktop.MacOs

fun Platform.isAndroid(): Boolean = this is Platform.Android

fun Platform.isDesktop(): Boolean = this is Platform.Desktop

fun Platform.isMobile(): Boolean = this is Platform.Android || this is Platform.Ios

// Why: a computer invites its user to get the phone app, in the sidebar and the Profile tab; a phone already runs it.
fun Platform.isMobileAppOffered(): Boolean = !isMobile()
