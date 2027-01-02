package com.quare.bibleplanner.core.user.domain.exception

import com.quare.bibleplanner.core.connection.domain.ServerTroubleFailure

class SessionRenewalException :
    IllegalStateException("Could not renew the session"),
    ServerTroubleFailure
