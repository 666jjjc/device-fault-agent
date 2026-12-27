package com.dms.faultagent.eval;

import java.util.ArrayList;
import java.util.List;

public class EvalCase {

    private String id;
    private String deviceCode;
    private String query;
    private List<String> expectedSourceIds = new ArrayList<>();

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDeviceCode() {
        return deviceCode;
    }

    public void setDeviceCode(String deviceCode) {
        this.deviceCode = deviceCode;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public List<String> getExpectedSourceIds() {
        return expectedSourceIds;
    }

    public void setExpectedSourceIds(List<String> expectedSourceIds) {
        this.expectedSourceIds = expectedSourceIds;
    }
}
