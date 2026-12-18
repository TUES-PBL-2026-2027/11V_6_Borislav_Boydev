package com.example.myapplication.data;

/** Why a repository call failed. The UI turns each one into a message. */
public enum DataError {
    NETWORK,
    NOT_SIGNED_IN,
    NOT_FOUND,
    /** No device has this sticker code, or its secret part is wrong. */
    INVALID_DEVICE_CODE,
    /** The device already belongs to another profile. */
    DEVICE_ALREADY_CLAIMED,
    UNKNOWN
}
