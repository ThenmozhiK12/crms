
function formatToIndianCurrency(numStr) {
    let num = parseFloat(numStr);
    if (isNaN(num) || num === 0) return "\u20B90";

    let formatted = "";
    if (num >= 10000000) {
        formatted = (num / 10000000).toFixed(2).replace(/\.00$/, '') + ' Cr';
    } else if (num >= 100000) {
        formatted = (num / 100000).toFixed(2).replace(/\.00$/, '') + ' L';
    } else if (num >= 1000) {
        formatted = (num / 1000).toFixed(2).replace(/\.00$/, '') + ' K';
    } else {
        formatted = num.toFixed(2).replace(/\.00$/, '');
    }
    return "\u20B9" + formatted;
}

function getCurrencySymbol(code) {
    switch ((code || 'INR').toUpperCase()) {
        case 'USD': return '$';
        case 'EUR': return '\u20AC';
        case 'GBP': return '\u00A3';
        case 'INR': default: return '\u20B9';
    }
}

function getLocaleForCurrency(code) {
    switch ((code || 'INR').toUpperCase()) {
        case 'USD': return 'en-US';
        case 'EUR': return 'en-US';
        case 'GBP': return 'en-GB';
        case 'INR': default: return 'en-IN';
    }
}

function formatRealCurrency(numStr, currencyCode) {
    let num = parseFloat(numStr);
    if (isNaN(num) || num === 0) return getCurrencySymbol(currencyCode) + "0.00";
    var symbol = getCurrencySymbol(currencyCode);
    var locale = getLocaleForCurrency(currencyCode);
    return symbol + num.toLocaleString(locale, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
}

document.addEventListener("DOMContentLoaded", function () {
    document.querySelectorAll(".format-currency-value").forEach(function (el) {
        var rawVal = el.getAttribute("data-raw-val");
        if (rawVal !== null) {
            el.textContent = formatToIndianCurrency(rawVal);
        }
    });

    document.querySelectorAll(".format-real-currency").forEach(function (el) {
        var rawVal = el.getAttribute("data-raw-val");
        var currency = el.getAttribute("data-currency");
        if (rawVal !== null) {
            el.textContent = formatRealCurrency(rawVal, currency);
        }
    });
});
