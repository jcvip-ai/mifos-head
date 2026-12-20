package org.mifos.cashflow.web;

import java.util.List;

public record ErrorItem(String code, List<Object> args, String message) {
}
