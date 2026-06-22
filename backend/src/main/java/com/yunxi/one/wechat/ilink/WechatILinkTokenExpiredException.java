package com.yunxi.one.wechat.ilink;

import com.yunxi.one.common.api.BusinessException;

public class WechatILinkTokenExpiredException extends BusinessException {

    public WechatILinkTokenExpiredException(String message) {
        super(40120, message);
    }
}
