package com.seoulgyeol.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

/**
 * 서울 열린데이터광장 culturalEventInfo 응답 JSON 의 구조를 그대로 옮긴 DTO. (Gson 이 JSON → 이 객체로 변환)
 *
 * 정상 응답:  {"culturalEventInfo":{"list_total_count":19896,"RESULT":{"CODE":"INFO-000",...},"row":[{...}]}}
 * 오류 응답:  {"RESULT":{"CODE":"INFO-200","MESSAGE":"해당하는 데이터가 없습니다."}}   (최상위에 RESULT)
 */
public class SeoulApiResponse {

    @SerializedName("culturalEventInfo")
    public Info info;

    /** 오류 응답일 때만 최상위에 온다. */
    @SerializedName("RESULT")
    public Result result;

    public static class Info {
        @SerializedName("list_total_count")
        public int totalCount;

        @SerializedName("RESULT")
        public Result result;

        public List<Row> row;
    }

    public static class Result {
        @SerializedName("CODE")
        public String code;

        @SerializedName("MESSAGE")
        public String message;
    }

    /** 행사 한 건. API 필드명(대문자)을 그대로 쓰고, 값은 모두 문자열로 받는다. */
    public static class Row {
        @SerializedName("CODENAME") public String category;
        @SerializedName("GUNAME") public String district;
        @SerializedName("TITLE") public String title;
        @SerializedName("DATE") public String dateText;
        @SerializedName("PLACE") public String place;
        @SerializedName("ORG_NAME") public String orgName;
        @SerializedName("USE_TRGT") public String target;
        @SerializedName("USE_FEE") public String fee;
        @SerializedName("PLAYER") public String player;
        @SerializedName("PROGRAM") public String program;
        @SerializedName("ETC_DESC") public String etcDesc;
        @SerializedName("ORG_LINK") public String orgLink;
        @SerializedName("MAIN_IMG") public String mainImg;
        @SerializedName("STRTDATE") public String startDate;
        @SerializedName("END_DATE") public String endDate;
        @SerializedName("LOT") public String lot;
        @SerializedName("LAT") public String lat;
        @SerializedName("IS_FREE") public String isFree;
        @SerializedName("HMPG_ADDR") public String homepage;
        @SerializedName("PRO_TIME") public String proTime;
    }
}
