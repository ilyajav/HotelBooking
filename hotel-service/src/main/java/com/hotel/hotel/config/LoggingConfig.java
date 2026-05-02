package com.hotel.hotel.config;

import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.PrimitiveIterator;
import java.util.UUID;

@Component
public class LoggingConfig extends OncePerRequestFilter
{
    private static final String TRACE_ID_HEADER  = "X-Trace-Id";
    private static final String requestIDKeyword = "requestId";
    private static final String traceIDKeyword   = "traceId";
    private static final String methodKeyword    = "method";
    private static final String uriKeyword       = "uri";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, 
                                  FilterChain filterChain) throws ServletException, IOException
    {
        
        String traceId = request.getHeader(TRACE_ID_HEADER);
        if (traceId == null || traceId.isEmpty())
        {
            traceId = UUID.randomUUID().toString();
        }
        
        MDC.put(traceIDKeyword, traceId);
        MDC.put(requestIDKeyword, UUID.randomUUID().toString());
        MDC.put(methodKeyword, request.getMethod());
        MDC.put(uriKeyword, request.getRequestURI());
        
        try
        {
            filterChain.doFilter(request, response);
        }
        finally
        {
            MDC.clear();
        }
    }
}
