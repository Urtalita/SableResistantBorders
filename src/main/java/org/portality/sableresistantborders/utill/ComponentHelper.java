package org.portality.sableresistantborders.utill;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.Arrays;

public class ComponentHelper {
    public static final String[] SGA_CHARS = {
            "ᔑ", "ʖ", "ᓵ", "↸", "ᒷ", "⎓", "⊣", "⍑", "╎", "⋮", "ꖌ", "ꖎ", "ᒲ",
            "リ", "\uD835\uDE79", "!¡", "ᑑ", "∷", "ᓭ", "ℸ ̣", "⚍", "⍊", "∴", "̇̇/", "||", "⨅"
    };

    public static final String[] ALPHABET = {
            "a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m",
            "n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "̇x", "y", "z"
    };

    public static final char[] EXCLUDED  = {
       ' ', '-', '.', ',', '1', '2', '3', '4', '5', '6', '7', '8', '9', '0'
    };

    public static boolean isExcluded(char c){
        for(char ch : EXCLUDED){
            if(ch == c){
                return true;
            }
        }
        return false;
    }

    public static String randomSgaChar(RandomSource randomSource){
        int index = randomSource.nextInt(SGA_CHARS.length);
        return SGA_CHARS[Mth.clamp(index, 0, Math.min(index, SGA_CHARS.length - 1))];
    }

    public static Component replaceSgaWithChance(String string, double chance, RandomSource source){
        StringBuilder builder = new StringBuilder();

        for(char c : string.toCharArray()){

            if (isExcluded(c)){
                builder.append(c);
                continue;
            }

            if(source.nextFloat() > chance){
                builder.append(c);
            } else {
                builder.append(randomSgaChar(source));
            }
        }

        return Component.literal(builder.toString());
    }

    public static Component prepareComponent(double number){
        int level = Math.toIntExact(Math.round(number * 10));
        if(level == 0) level = 1;
        Component inner = Component.literal("#".repeat(level)).withStyle(ChatFormatting.DARK_AQUA);
        return Component.literal("[").withStyle(ChatFormatting.DARK_GRAY).append(inner).append(Component.literal("]").withStyle(ChatFormatting.DARK_GRAY));
    }

    public static String prepareNumberForComponent(double number){
        String measuredIntensity = String.valueOf(Math.round(number * 100) / 100d);
        if(measuredIntensity.length() == 3) measuredIntensity = measuredIntensity + "0";
        if(measuredIntensity.length() == 1) measuredIntensity = measuredIntensity + ".00";
        return measuredIntensity;
    }

    public static boolean containsSga(String text){
        for(String s : SGA_CHARS){
            if(text.contains(s)) return true;
        }

        return false;
    }

    public static String translateSga(String text){
        for(int i = 0; i < SGA_CHARS.length; i++){
            text = text.replace(SGA_CHARS[i], ALPHABET[i]);
        }

        return text;
    }

    public static String translateToSga(String text){
        for(int i = 0; i < SGA_CHARS.length; i++){
            text = text.replace(ALPHABET[i], SGA_CHARS[i]);
        }

        return text;
    }

    public static boolean isNumeric(String str) {
        if (str == null || str.isBlank()) {
            return false;
        }
        try {
            Double.parseDouble(str);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
