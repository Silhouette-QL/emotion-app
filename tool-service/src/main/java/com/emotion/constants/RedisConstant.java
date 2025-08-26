package com.emotion.constants;

public interface RedisConstant {
    String PHONE_SENT = "code:phone:";

    String REPEAT_SENT = "code:repeat:";

    String TOKEN_PREFIX = "login:token:";

    String RECORD_LIKE_SET = "record:like:set:";

    String RECORD_LIKE_UPDATE = "record:like:update:";

    String RECORD_LIKE_COUNT = "record:like:count:";

    String COMMENT_LIKE_PREFIX = "comment:like:set:";

    String COMMENT_LIKE_COUNT = "comment:like:count:";

    String COMMENT_LIKE_UPDATE = "comment:like:update:";

    String SORTED_USER_PREFIX = "sorted:user:";

    String FOLLOW_USER_PREFIX = "follow:user:set:";

    String FANS_USER_PREFIX = "fans:user:set:";

    String FOLLOW_CHANGE_PREFIX = "follow:change:";

    String FOLLOW_INFO_PREFIX = "follow:info:";

    String USER_INFO_PREFIX = "user:info:";

    String TOTAL_LIKE_COUNT_PREFIX = "total:like:count:user:";


    String USER_SEARCH_HISTORY_KEY = "search:history:%s";
    String HOT_SEARCH_KEY_PREFIX = "search:hot:";
    String SEARCH_WORD_COUNT_KEY = "search:word:count";
    String SEARCH_WORD_COUNT_KEY_DAILY = "search:word:count:daily:%s";

    // 热榜相关
    String HOT_RECORD = "hot:records";

    String HOT_RECORDS_EMOTION = "hot:records:emotion:";
}
