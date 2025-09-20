package com.tisawesomeness.chunkdeputy;

public class Util {

    public static String joinedWithoutFirstArg(String[] args) {
        assert args.length > 1;
        return String.join(" ", args).substring(args[0].length() + 1);
    }

}
