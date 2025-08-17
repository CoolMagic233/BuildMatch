package me.coolmagic233.buildmatch.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class StringGenerator {

    private final Random RANDOM = new Random();

    private List<String> generatedString = new ArrayList<>();

    private final String string = "QWERTYUIOPASDFGHJKLZXCVBNMqwertyuiopasdfghjklzxcvbnm";


    public String generate(){
        StringBuilder builder;
        String newString;
        do {
            builder = new StringBuilder();
            for (int i = 0; i < 5; i++) {
                builder.append(string.charAt(RANDOM.nextInt(string.length())));
            }
            newString = builder.toString();
        } while (generatedString.contains(newString));

        generatedString.add(newString);
        return newString;
    }

    public void use(String string){
        generatedString.remove(string);
    }
}
