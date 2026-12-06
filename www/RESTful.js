var exec = require('cordova/exec');

// Splits the call arguments into the required ones, the optional ones (which can
// be left out from the end) and the success/error callbacks (the first function).
function splitArgs(args, required, optional) {
    var a = Array.prototype.slice.call(args);
    var i = required;
    var opts = [];
    while (i < a.length && typeof a[i] !== 'function' && opts.length < optional) {
        opts.push(a[i] == null ? null : a[i]);
        i++;
    }
    while (opts.length < optional) {
        opts.push(null);
    }
    return { fixed: a.slice(0, required), opts: opts, success: a[i], error: a[i + 1] };
}

// authorization (optional): value of the Authorization header, e.g. "Bearer xyz".
//   When given, it is used instead of basic auth with user/pass.
// headers (optional): object { "Header-Name": "value", ... }
// timeout (optional): in milliseconds; left out, 0 or null uses the default (10 seconds)
// get(user, pass, url, [authorization], [headers], [timeout], success, error)
exports.get = function(user, pass, url /*, authorization, headers, timeout, success, error */) {
    var p = splitArgs(arguments, 3, 3);
    exec(p.success, p.error, "RESTful", "get", p.fixed.concat(p.opts));
};

exports.getSimple = function(arg0, success, error) {
    exec(success, error, "RESTful", "getSimple", [arg0]);
};

// body: text, sent as is
// timeout: in milliseconds; 0 or null uses the default (10 seconds)
// contentType (optional): Content-Type of the body. Left out, null or empty:
//   no Content-Type header (unless one is given in headers)
// authorization (optional): value of the Authorization header, e.g. "Bearer xyz".
//   When given, it is used instead of basic auth with user/pass.
// headers (optional): object { "Header-Name": "value", ... }
// post(user, pass, url, body, timeout, [contentType], [authorization], [headers], success, error)
exports.post = function(user, pass, url, body, timeout /*, contentType, authorization, headers, success, error */) {
    var p = splitArgs(arguments, 5, 3);
    exec(p.success, p.error, "RESTful", "post", p.fixed.concat(p.opts));
};

exports.checkAdmin = function(arg0, arg1, arg2, success, error) {
    exec(success, error, "RESTful", "checkAdmin", [arg0, arg1, arg2]);
};

exports.isReachable = function(arg0, success, error) {
    exec(success, error, "RESTful", "isReachable", [arg0]);
};

exports.checkService = function(arg0, success, error) {
    exec(success, error, "RESTful", "checkService", [arg0]);
};


