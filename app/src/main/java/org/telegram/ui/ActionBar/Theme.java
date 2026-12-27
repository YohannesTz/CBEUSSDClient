/*
 * Colour names are from Telegram for Android v8.9.3. Most values are SantimTrack's ink-and-grey theme.
 * It is licensed under GNU GPL v. 2 or later. See LICENSE.
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 *
 * Reduced to what SantimTrack uses. Generated table; edit the values freely.
 */
package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.shapes.OvalShape;

import org.telegram.messenger.AndroidUtilities;

import java.util.HashMap;

public final class Theme {
    public interface ResourcesProvider { Integer getColor(String key); }

    public static final String key_actionBarDefault = "actionBarDefault";
    public static final String key_actionBarDefaultIcon = "actionBarDefaultIcon";
    public static final String key_actionBarDefaultSelector = "actionBarDefaultSelector";
    public static final String key_actionBarDefaultSubmenuBackground = "actionBarDefaultSubmenuBackground";
    public static final String key_actionBarDefaultSubtitle = "actionBarDefaultSubtitle";
    public static final String key_actionBarDefaultTitle = "actionBarDefaultTitle";
    public static final String key_actionBarTabActiveText = "actionBarTabActiveText";
    public static final String key_actionBarTabLine = "actionBarTabLine";
    public static final String key_actionBarTabSelector = "actionBarTabSelector";
    public static final String key_actionBarTabUnactiveText = "actionBarTabUnactiveText";
    public static final String key_avatar_backgroundArchived = "avatar_backgroundArchived";
    public static final String key_avatar_backgroundBlue = "avatar_backgroundBlue";
    public static final String key_avatar_backgroundCyan = "avatar_backgroundCyan";
    public static final String key_avatar_backgroundGreen = "avatar_backgroundGreen";
    public static final String key_avatar_backgroundOrange = "avatar_backgroundOrange";
    public static final String key_avatar_backgroundPink = "avatar_backgroundPink";
    public static final String key_avatar_backgroundRed = "avatar_backgroundRed";
    public static final String key_avatar_backgroundSaved = "avatar_backgroundSaved";
    public static final String key_avatar_backgroundViolet = "avatar_backgroundViolet";
    public static final String key_avatar_text = "avatar_text";
    public static final String key_chats_actionBackground = "chats_actionBackground";
    public static final String key_chats_actionIcon = "chats_actionIcon";
    public static final String key_chats_actionPressedBackground = "chats_actionPressedBackground";
    public static final String key_chats_date = "chats_date";
    public static final String key_chats_menuBackground = "chats_menuBackground";
    public static final String key_chats_menuItemIcon = "chats_menuItemIcon";
    public static final String key_chats_menuItemText = "chats_menuItemText";
    public static final String key_chats_menuName = "chats_menuName";
    public static final String key_chats_menuPhoneCats = "chats_menuPhoneCats";
    public static final String key_chats_menuTopBackgroundCats = "chats_menuTopBackgroundCats";
    public static final String key_chats_message = "chats_message";
    public static final String key_chats_name = "chats_name";
    public static final String key_chats_pinnedOverlay = "chats_pinnedOverlay";
    public static final String key_dialogBackground = "dialogBackground";
    public static final String key_dialogIcon = "dialogIcon";
    public static final String key_dialogSearchBackground = "dialogSearchBackground";
    public static final String key_dialogTextBlack = "dialogTextBlack";
    public static final String key_divider = "divider";
    public static final String key_emptyListPlaceholder = "emptyListPlaceholder";
    public static final String key_featuredStickers_addButton = "featuredStickers_addButton";
    public static final String key_featuredStickers_addButtonPressed = "featuredStickers_addButtonPressed";
    public static final String key_featuredStickers_buttonText = "featuredStickers_buttonText";
    public static final String key_graySection = "graySection";
    public static final String key_graySectionText = "graySectionText";
    public static final String key_listSelector = "listSelector";
    public static final String key_progressCircle = "progressCircle";
    public static final String key_statisticChartHintLine = "statisticChartHintLine";
    public static final String key_switch2Track = "switch2Track";
    public static final String key_switch2TrackChecked = "switch2TrackChecked";
    public static final String key_switchTrack = "switchTrack";
    public static final String key_switchTrackBlueSelector = "switchTrackBlueSelector";
    public static final String key_switchTrackBlueSelectorChecked = "switchTrackBlueSelectorChecked";
    public static final String key_switchTrackChecked = "switchTrackChecked";
    public static final String key_undo_background = "undo_background";
    public static final String key_undo_cancelColor = "undo_cancelColor";
    public static final String key_undo_infoColor = "undo_infoColor";
    public static final String key_windowBackgroundGray = "windowBackgroundGray";
    public static final String key_windowBackgroundGrayShadow = "windowBackgroundGrayShadow";
    public static final String key_windowBackgroundWhite = "windowBackgroundWhite";
    public static final String key_windowBackgroundWhiteBlackText = "windowBackgroundWhiteBlackText";
    public static final String key_windowBackgroundWhiteBlueHeader = "windowBackgroundWhiteBlueHeader";
    public static final String key_windowBackgroundWhiteBlueText = "windowBackgroundWhiteBlueText";
    public static final String key_windowBackgroundWhiteGrayIcon = "windowBackgroundWhiteGrayIcon";
    public static final String key_windowBackgroundWhiteGrayText = "windowBackgroundWhiteGrayText";
    public static final String key_windowBackgroundWhiteGrayText2 = "windowBackgroundWhiteGrayText2";
    public static final String key_windowBackgroundWhiteGrayText3 = "windowBackgroundWhiteGrayText3";
    public static final String key_windowBackgroundWhiteGrayText4 = "windowBackgroundWhiteGrayText4";
    public static final String key_windowBackgroundWhiteGreenText = "windowBackgroundWhiteGreenText";
    public static final String key_windowBackgroundWhiteHintText = "windowBackgroundWhiteHintText";
    public static final String key_windowBackgroundWhiteInputField = "windowBackgroundWhiteInputField";
    public static final String key_windowBackgroundWhiteInputFieldActivated = "windowBackgroundWhiteInputFieldActivated";
    public static final String key_windowBackgroundWhiteLinkText = "windowBackgroundWhiteLinkText";
    public static final String key_windowBackgroundWhiteRedText5 = "windowBackgroundWhiteRedText5";
    public static final String key_windowBackgroundWhiteValueText = "windowBackgroundWhiteValueText";

    private static final HashMap<String, int[]> COLORS = new HashMap<>();

    static {
        COLORS.put(key_actionBarDefault, new int[]{0xffffffff, 0xff1a1a1a});
        COLORS.put(key_actionBarDefaultIcon, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_actionBarDefaultSelector, new int[]{0x14000000, 0x1effffff});
        COLORS.put(key_actionBarDefaultSubmenuBackground, new int[]{0xffffffff, 0xff293849});
        COLORS.put(key_actionBarDefaultSubtitle, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_actionBarDefaultTitle, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_actionBarTabActiveText, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_actionBarTabLine, new int[]{0xff111111, 0xffffffff});
        COLORS.put(key_actionBarTabSelector, new int[]{0xfff1f1f1, 0xff262626});
        COLORS.put(key_actionBarTabUnactiveText, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_avatar_backgroundArchived, new int[]{0xffa9b6c1, 0xff384b5a});
        COLORS.put(key_avatar_backgroundBlue, new int[]{0xff549cdd, 0xff549cdd});
        COLORS.put(key_avatar_backgroundCyan, new int[]{0xff5fbed5, 0xff5fbed5});
        COLORS.put(key_avatar_backgroundGreen, new int[]{0xff76c84d, 0xff76c84d});
        COLORS.put(key_avatar_backgroundOrange, new int[]{0xfff28c48, 0xfff2bc64});
        COLORS.put(key_avatar_backgroundPink, new int[]{0xfff2749a, 0xfff2749a});
        COLORS.put(key_avatar_backgroundRed, new int[]{0xffe56555, 0xffe86c6a});
        COLORS.put(key_avatar_backgroundSaved, new int[]{0xff66bffa, 0xff66bffa});
        COLORS.put(key_avatar_backgroundViolet, new int[]{0xff8e85ee, 0xff8e85ee});
        COLORS.put(key_avatar_text, new int[]{0xffffffff, 0xffffffff});
        COLORS.put(key_chats_actionBackground, new int[]{0xff111111, 0xffffffff});
        COLORS.put(key_chats_actionIcon, new int[]{0xffffffff, 0xff111111});
        COLORS.put(key_chats_actionPressedBackground, new int[]{0xff333333, 0xffe0e0e0});
        COLORS.put(key_chats_date, new int[]{0xff95999c, 0xff737f8b});
        COLORS.put(key_chats_menuBackground, new int[]{0xffffffff, 0xff1a1a1a});
        COLORS.put(key_chats_menuItemIcon, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_chats_menuItemText, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_chats_menuName, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_chats_menuPhoneCats, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_chats_menuTopBackgroundCats, new int[]{0xffffffff, 0xff1a1a1a});
        COLORS.put(key_chats_message, new int[]{0xff8b8d8f, 0xff7d8b99});
        COLORS.put(key_chats_name, new int[]{0xff222222, 0xffe9eef4});
        COLORS.put(key_chats_pinnedOverlay, new int[]{0x08000000, 0x00ffffff});
        COLORS.put(key_dialogBackground, new int[]{0xffffffff, 0xff1a1a1a});
        COLORS.put(key_dialogIcon, new int[]{0xff676b70, 0xff8b9baa});
        COLORS.put(key_dialogSearchBackground, new int[]{0xfff2f4f5, 0xff2a394b});
        COLORS.put(key_dialogTextBlack, new int[]{0xff222222, 0xfff6f6f6});
        COLORS.put(key_divider, new int[]{0xffe8e8e8, 0xff2a2a2a});
        COLORS.put(key_emptyListPlaceholder, new int[]{0xff959595, 0xff7d8b99});
        COLORS.put(key_featuredStickers_addButton, new int[]{0xff111111, 0xffffffff});
        COLORS.put(key_featuredStickers_addButtonPressed, new int[]{0xff333333, 0xffe0e0e0});
        COLORS.put(key_featuredStickers_buttonText, new int[]{0xffffffff, 0xff111111});
        COLORS.put(key_graySection, new int[]{0xfff3f3f3, 0xff0b0b0b});
        COLORS.put(key_graySectionText, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_listSelector, new int[]{0x0f000000, 0x14ffffff});
        COLORS.put(key_progressCircle, new int[]{0xff111111, 0xffffffff});
        COLORS.put(key_statisticChartHintLine, new int[]{0x1a182d3b, 0x1affffff});
        COLORS.put(key_switch2Track, new int[]{0xffc4c4c4, 0xff4d4d4d});
        COLORS.put(key_switch2TrackChecked, new int[]{0xff1db954, 0xff2bd86a});
        COLORS.put(key_switchTrack, new int[]{0xffc4c4c4, 0xff4d4d4d});
        COLORS.put(key_switchTrackBlueSelector, new int[]{0x14000000, 0x1effffff});
        COLORS.put(key_switchTrackBlueSelectorChecked, new int[]{0x211db954, 0x322bd86a});
        COLORS.put(key_switchTrackChecked, new int[]{0xff1db954, 0xff2bd86a});
        COLORS.put(key_undo_background, new int[]{0xf2111111, 0xf5333333});
        COLORS.put(key_undo_cancelColor, new int[]{0xff2bd86a, 0xff2bd86a});
        COLORS.put(key_undo_infoColor, new int[]{0xffffffff, 0xffffffff});
        COLORS.put(key_windowBackgroundGray, new int[]{0xfff3f3f3, 0xff0b0b0b});
        COLORS.put(key_windowBackgroundGrayShadow, new int[]{0xff000000, 0xff000000});
        COLORS.put(key_windowBackgroundWhite, new int[]{0xffffffff, 0xff1a1a1a});
        COLORS.put(key_windowBackgroundWhiteBlackText, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_windowBackgroundWhiteBlueHeader, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_windowBackgroundWhiteBlueText, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_windowBackgroundWhiteGrayIcon, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_windowBackgroundWhiteGrayText, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_windowBackgroundWhiteGrayText2, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_windowBackgroundWhiteGrayText3, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_windowBackgroundWhiteGrayText4, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_windowBackgroundWhiteGreenText, new int[]{0xff14833b, 0xff2bd86a});
        COLORS.put(key_windowBackgroundWhiteHintText, new int[]{0xff6b6b6b, 0xffa0a0a0});
        COLORS.put(key_windowBackgroundWhiteInputField, new int[]{0xfff1f1f1, 0xff262626});
        COLORS.put(key_windowBackgroundWhiteInputFieldActivated, new int[]{0xff111111, 0xffffffff});
        COLORS.put(key_windowBackgroundWhiteLinkText, new int[]{0xff111111, 0xfff2f2f2});
        COLORS.put(key_windowBackgroundWhiteRedText5, new int[]{0xffe11900, 0xffff6b57});
        COLORS.put(key_windowBackgroundWhiteValueText, new int[]{0xff6b6b6b, 0xffa0a0a0});
    }

    /** Telegram's own blue values, for the people who miss them. Anything left out is the same in both. */
    private static final HashMap<String, int[]> CLASSIC = new HashMap<>();

    static {
        CLASSIC.put(key_actionBarDefault, new int[]{0xff527da3, 0xff212d3b});
        CLASSIC.put(key_actionBarDefaultIcon, new int[]{0xffffffff, 0xffffffff});
        CLASSIC.put(key_actionBarDefaultSelector, new int[]{0xff406d94, 0x1ecfe8ff});
        CLASSIC.put(key_actionBarDefaultSubtitle, new int[]{0xffd5e8f7, 0x6edbedff});
        CLASSIC.put(key_actionBarDefaultTitle, new int[]{0xffffffff, 0xffffffff});
        CLASSIC.put(key_actionBarTabActiveText, new int[]{0xffffffff, 0xff6abfff});
        CLASSIC.put(key_actionBarTabLine, new int[]{0xffffffff, 0xff64adff});
        CLASSIC.put(key_actionBarTabSelector, new int[]{0xff406d94, 0x3736546a});
        CLASSIC.put(key_actionBarTabUnactiveText, new int[]{0xffd5e8f7, 0xff8b97a2});
        CLASSIC.put(key_chats_actionBackground, new int[]{0xff65a9e0, 0xff5fa3de});
        CLASSIC.put(key_chats_actionIcon, new int[]{0xffffffff, 0xffffffff});
        CLASSIC.put(key_chats_actionPressedBackground, new int[]{0xff569dd6, 0xff569dd6});
        CLASSIC.put(key_chats_menuBackground, new int[]{0xffffffff, 0xff1b242f});
        CLASSIC.put(key_chats_menuItemIcon, new int[]{0xff889198, 0xff7e8d9a});
        CLASSIC.put(key_chats_menuItemText, new int[]{0xff444444, 0xf4ffffff});
        CLASSIC.put(key_chats_menuName, new int[]{0xffffffff, 0xffffffff});
        CLASSIC.put(key_chats_menuPhoneCats, new int[]{0xffc2e5ff, 0xff7c90a4});
        CLASSIC.put(key_chats_menuTopBackgroundCats, new int[]{0xff598fba, 0xff23303f});
        CLASSIC.put(key_dialogBackground, new int[]{0xffffffff, 0xff212d3b});
        CLASSIC.put(key_divider, new int[]{0xffd9d9d9, 0x95000000});
        CLASSIC.put(key_featuredStickers_addButton, new int[]{0xff50a8eb, 0xff50a8eb});
        CLASSIC.put(key_featuredStickers_addButtonPressed, new int[]{0xff439bde, 0xff439bde});
        CLASSIC.put(key_featuredStickers_buttonText, new int[]{0xffffffff, 0xffffffff});
        CLASSIC.put(key_graySection, new int[]{0xfff5f5f5, 0xff141d27});
        CLASSIC.put(key_graySectionText, new int[]{0xff82878a, 0xff7d8b99});
        CLASSIC.put(key_listSelector, new int[]{0x0f000000, 0x14e6f7ff});
        CLASSIC.put(key_progressCircle, new int[]{0xff1c93e3, 0xff64b5fd});
        CLASSIC.put(key_switch2Track, new int[]{0xfff57e7e, 0xfff57e7e});
        CLASSIC.put(key_switch2TrackChecked, new int[]{0xff52ade9, 0xff52ade9});
        CLASSIC.put(key_switchTrack, new int[]{0xffb0b5ba, 0xff5d7484});
        CLASSIC.put(key_switchTrackBlueSelector, new int[]{0x17404a53, 0x19b9ddfa});
        CLASSIC.put(key_switchTrackBlueSelectorChecked, new int[]{0x21024781, 0x328cd7ff});
        CLASSIC.put(key_switchTrackChecked, new int[]{0xff52ade9, 0xff61a3d7});
        CLASSIC.put(key_undo_background, new int[]{0xea272f38, 0xf525303b});
        CLASSIC.put(key_undo_cancelColor, new int[]{0xff85caff, 0xff85caff});
        CLASSIC.put(key_windowBackgroundGray, new int[]{0xfff0f0f0, 0xff151e27});
        CLASSIC.put(key_windowBackgroundWhite, new int[]{0xffffffff, 0xff1d2733});
        CLASSIC.put(key_windowBackgroundWhiteBlackText, new int[]{0xff222222, 0xffffffff});
        CLASSIC.put(key_windowBackgroundWhiteBlueHeader, new int[]{0xff3a95d5, 0xff79c4fc});
        CLASSIC.put(key_windowBackgroundWhiteBlueText, new int[]{0xff4092cd, 0xff64b5ef});
        CLASSIC.put(key_windowBackgroundWhiteGrayIcon, new int[]{0xff81868b, 0xff7d8b99});
        CLASSIC.put(key_windowBackgroundWhiteGrayText, new int[]{0xff838c96, 0xff7d8b99});
        CLASSIC.put(key_windowBackgroundWhiteGrayText2, new int[]{0xff82868a, 0x6ff1fdff});
        CLASSIC.put(key_windowBackgroundWhiteGrayText3, new int[]{0xff999999, 0xff7d8b99});
        CLASSIC.put(key_windowBackgroundWhiteGrayText4, new int[]{0xff808080, 0xc87d8b99});
        CLASSIC.put(key_windowBackgroundWhiteGreenText, new int[]{0xff26972c, 0xff61bd67});
        CLASSIC.put(key_windowBackgroundWhiteHintText, new int[]{0xffa8a8a8, 0xff7d8b99});
        CLASSIC.put(key_windowBackgroundWhiteInputField, new int[]{0xfff2f4f5, 0xff2a394b});
        CLASSIC.put(key_windowBackgroundWhiteInputFieldActivated, new int[]{0xff37a9f0, 0xff6eb2ef});
        CLASSIC.put(key_windowBackgroundWhiteLinkText, new int[]{0xff2678b6, 0xff5eabe1});
        CLASSIC.put(key_windowBackgroundWhiteRedText5, new int[]{0xffed3939, 0xffee686f});
        CLASSIC.put(key_windowBackgroundWhiteValueText, new int[]{0xff3a95d5, 0xe079c4fc});
    }

    private static boolean dark, classic;
    public static final Paint dividerPaint = new Paint();
    public static final Paint checkboxSquare_eraserPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    static {
        dividerPaint.setStrokeWidth(1);
        checkboxSquare_eraserPaint.setColor(0);
        checkboxSquare_eraserPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
    }

    public static void apply(boolean night, boolean old) {
        dark = night;
        classic = old;
        dividerPaint.setColor(getColor(key_divider));
    }

    public static boolean isDark() { return dark; }

    public static int getColor(String key) {
        int[] c = classic ? CLASSIC.getOrDefault(key, COLORS.get(key)) : COLORS.get(key);
        return c == null ? 0xffff0000 : c[dark ? 1 : 0];
    }

    public static int getColor(String key, ResourcesProvider provider) {
        Integer c = provider == null ? null : provider.getColor(key);
        return c != null ? c : getColor(key);
    }

    public static Drawable getThemedDrawable(Context context, int res, int color) {
        Drawable d = context.getDrawable(res).mutate();
        d.setColorFilter(new PorterDuffColorFilter(color, PorterDuff.Mode.MULTIPLY));
        return d;
    }

    public static Drawable getThemedDrawable(Context context, int res, String key) { return getThemedDrawable(context, res, getColor(key)); }

    public static Drawable getSelectorDrawable(boolean white) {
        ColorDrawable mask = new ColorDrawable(0xffffffff);
        return new RippleDrawable(ColorStateList.valueOf(getColor(key_listSelector)), white ? new ColorDrawable(getColor(key_windowBackgroundWhite)) : null, mask);
    }

    /** Borderless round ripple, as on action bar buttons. */
    public static Drawable createSelectorDrawable(int color) { return createSelectorDrawable(color, 1); }

    public static Drawable createSelectorDrawable(int color, int maskType) {
        RippleDrawable r = new RippleDrawable(ColorStateList.valueOf(color), null, maskType == 2 ? new ColorDrawable(0xffffffff) : null);
        if (maskType == 1) r.setRadius(AndroidUtilities.dp(20));
        return r;
    }

    public static Drawable createSimpleSelectorCircleDrawable(int size, int color, int pressed) {
        ShapeDrawable d = new ShapeDrawable(new OvalShape());
        d.setIntrinsicWidth(size);
        d.setIntrinsicHeight(size);
        d.getPaint().setColor(color);
        ShapeDrawable mask = new ShapeDrawable(new OvalShape());
        mask.getPaint().setColor(0xffffffff);
        return new RippleDrawable(ColorStateList.valueOf(pressed), d, mask);
    }

    public static Drawable createSimpleSelectorRoundRectDrawable(int radius, int color, int pressed) {
        GradientDrawable d = new GradientDrawable(), mask = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        mask.setColor(0xffffffff);
        mask.setCornerRadius(radius);
        return new RippleDrawable(ColorStateList.valueOf(pressed), d, mask);
    }

    private Theme() {}
}
