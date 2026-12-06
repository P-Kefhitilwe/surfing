#include "json.h"

#include <cmath>
#include <cctype>
#include <sstream>

namespace surfing {

namespace {

std::string escapeString(const std::string& s) {
    std::string out;
    out.reserve(s.size() + 2);
    for (char c : s) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (static_cast<unsigned char>(c) < 0x20) {
                    char buf[8];
                    snprintf(buf, sizeof(buf), "\\u%04x", c);
                    out += buf;
                } else {
                    out += c;
                }
        }
    }
    return out;
}

std::string serializeValue(const JsonValue& v) {
    switch (v.type()) {
        case JsonValue::Type::Null: return "null";
        case JsonValue::Type::Bool: return v.asBool() ? "true" : "false";
        case JsonValue::Type::Number: {
            double n = v.asNumber();
            if (n == std::floor(n) && !std::isinf(n) && !std::isnan(n)) {
                return std::to_string(static_cast<int64_t>(n));
            }
            char buf[64];
            snprintf(buf, sizeof(buf), "%.17g", n);
            return buf;
        }
        case JsonValue::Type::String: return "\"" + escapeString(v.asString()) + "\"";
        case JsonValue::Type::Array: {
            std::string out = "[";
            bool first = true;
            for (const auto& e : v.asArray()) {
                if (!first) out += ",";
                out += serializeValue(e);
                first = false;
            }
            out += "]";
            return out;
        }
        case JsonValue::Type::Object: {
            std::string out = "{";
            bool first = true;
            for (const auto& [k, val] : v.asObject()) {
                if (!first) out += ",";
                out += "\"" + escapeString(k) + "\":" + serializeValue(val);
                first = false;
            }
            out += "}";
            return out;
        }
    }
    return "null";
}

} // namespace

std::string jsonSerialize(const JsonValue& v) {
    return serializeValue(v);
}

namespace {

struct Parser {
    const std::string* s;
    size_t pos = 0;

    void skipWs() {
        while (pos < s->size() && std::isspace(static_cast<unsigned char>((*s)[pos]))) pos++;
    }

    char peek() { skipWs(); return pos < s->size() ? (*s)[pos] : '\0'; }
    char next() { skipWs(); return pos < s->size() ? (*s)[pos++] : '\0'; }

    JsonValue parseValue() {
        char c = peek();
        if (c == '{') return parseObject();
        if (c == '[') return parseArray();
        if (c == '"') return JsonValue(parseString());
        if (c == 't') { parseLiteral("true"); return JsonValue(true); }
        if (c == 'f') { parseLiteral("false"); return JsonValue(false); }
        if (c == 'n') { parseLiteral("null"); return JsonValue(); }
        return JsonValue(parseNumber());
    }

    void parseLiteral(const std::string& lit) {
        for (char c : lit) {
            if (next() != c) throw std::runtime_error("invalid literal");
        }
    }

    std::string parseString() {
        next(); // consume opening quote
        std::string out;
        while (pos < s->size()) {
            char c = (*s)[pos++];
            if (c == '"') return out;
            if (c == '\\') {
                if (pos >= s->size()) throw std::runtime_error("unterminated escape");
                char e = (*s)[pos++];
                switch (e) {
                    case '"': out += '"'; break;
                    case '\\': out += '\\'; break;
                    case '/': out += '/'; break;
                    case 'b': out += '\b'; break;
                    case 'f': out += '\f'; break;
                    case 'n': out += '\n'; break;
                    case 'r': out += '\r'; break;
                    case 't': out += '\t'; break;
                    case 'u': {
                        if (pos + 4 > s->size()) throw std::runtime_error("invalid unicode");
                        std::string hex = s->substr(pos, 4);
                        pos += 4;
                        out += static_cast<char>(std::stoul(hex, nullptr, 16));
                        break;
                    }
                    default: throw std::runtime_error("invalid escape");
                }
            } else {
                out += c;
            }
        }
        throw std::runtime_error("unterminated string");
    }

    double parseNumber() {
        size_t start = pos;
        if (pos < s->size() && ((*s)[pos] == '-')) pos++;
        while (pos < s->size() && std::isdigit(static_cast<unsigned char>((*s)[pos]))) pos++;
        if (pos < s->size() && (*s)[pos] == '.') {
            pos++;
            while (pos < s->size() && std::isdigit(static_cast<unsigned char>((*s)[pos]))) pos++;
        }
        if (pos < s->size() && ((*s)[pos] == 'e' || (*s)[pos] == 'E')) {
            pos++;
            if (pos < s->size() && ((*s)[pos] == '+' || (*s)[pos] == '-')) pos++;
            while (pos < s->size() && std::isdigit(static_cast<unsigned char>((*s)[pos]))) pos++;
        }
        return std::stod(s->substr(start, pos - start));
    }

    JsonValue parseObject() {
        next(); // consume {
        std::unordered_map<std::string, JsonValue> obj;
        if (peek() == '}') { next(); return JsonValue(std::move(obj)); }
        while (true) {
            skipWs();
            if (peek() != '"') throw std::runtime_error("expected string key");
            std::string key = parseString();
            skipWs();
            if (next() != ':') throw std::runtime_error("expected colon");
            obj[std::move(key)] = parseValue();
            skipWs();
            char c = next();
            if (c == '}') break;
            if (c != ',') throw std::runtime_error("expected comma or brace");
        }
        return JsonValue(std::move(obj));
    }

    JsonValue parseArray() {
        next(); // consume [
        std::vector<JsonValue> arr;
        if (peek() == ']') { next(); return JsonValue(std::move(arr)); }
        while (true) {
            arr.push_back(parseValue());
            skipWs();
            char c = next();
            if (c == ']') break;
            if (c != ',') throw std::runtime_error("expected comma or bracket");
        }
        return JsonValue(std::move(arr));
    }
};

} // namespace

JsonValue jsonParse(const std::string& s) {
    Parser p{&s};
    JsonValue v = p.parseValue();
    p.skipWs();
    if (p.pos < s.size()) throw std::runtime_error("trailing characters");
    return v;
}

} // namespace surfing
