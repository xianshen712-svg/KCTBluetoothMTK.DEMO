package com.kct.bluetooth_demo;

/**
 * Created by thinkpad on 2017/3/13.
 */

public class MessageEvent {

    public static final String RECEIVE_DATA = "receive_data";
    public static final String CONNECT_STATE = "connect_state";

    public static final String RSP_INFO = "rsp_info";
    public static final String DEVICE_NOTI_INFO = "noti_info";

    private String message;
    private Object object;

    public MessageEvent(String message, Object object) {
        this.message = message;
        this.object = object;
    }

    public MessageEvent(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Object getObject() {
        return object;
    }

    public void setObject(Object object) {
        this.object = object;
    }


    public static class FirmwareInfo {
        final public String version;
        final int braceletType;
        final int platformCode;
        public FirmwareInfo(String version, int braceletType, int platformCode) {
            this.version = version;
            this.braceletType = braceletType;
            this.platformCode = platformCode;
        }
    }

    public static class AutoReconnect {
        public final boolean doConnect;
        public AutoReconnect(boolean doConnect) {
            this.doConnect = doConnect;
        }
    }

    public static class InDFUProgress {}

    public static class RealECGFileData {
        public final long timestampSeconds;
        public final int hartRate;
        public final byte[] ecgFileData;
        public RealECGFileData(long timestampSeconds, int hartRate, byte[] ecgFileData) {
            this.timestampSeconds = timestampSeconds;
            this.hartRate = hartRate;
            this.ecgFileData = ecgFileData;
        }
    }
}
