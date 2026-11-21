package com.hotel.loyalty.identity.security;

/**
 * Last link of the login chain: tells the client where to go next.
 * <p>
 * Replaces the monolith's RedirectHandler. There are no JSP pages any more,
 * so instead of an HTTP redirect the chain records the REST endpoint the
 * client should call first; it is returned in the login response.
 *
 * @since 2.0
 */
public class LandingPathHandler extends LoginPostHandler {

    @Override
    protected boolean doHandle(LoginContext ctx) {
        if (ctx.getRole() == 1) {
            ctx.setRedirectUrl("/api/admin/products");
        } else {
            ctx.setRedirectUrl("/api/guest/" + ctx.getUid() + "/my-points");
        }
        return true;
    }
}
