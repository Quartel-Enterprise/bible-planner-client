package com.quare.bibleplanner.core.model.route

/*
 * Why: a route that holds too little for a wide window: a page on narrow ones and a dialog over the screen below on
 * wide ones (docs/architecture/navigation.md#wide-dialogs). The Apple and web hosts read this mark; Android's entries
 * carry getWideDialogPane(), as its other scenes are chosen by metadata.
 */
sealed interface WideDialogNavRoute : NavRoute
