#pragma once

#include <string>
#include <unordered_map>
#include <variant>
#include <vector>
#include <cstdint>
#include <stdexcept>

namespace surfing {

class JsonValue {
public:
    enum class Type { Null, Bool, Number, String, Array, Object };

    JsonValue() : type_(Type::Null) {}
    JsonValue(bool v) : type_(Type::Bool), bool_(v) {}
    JsonValue(double v) : type_(Type::Number), num_(v) {}
    JsonValue(int64_t v) : type_(Type::Number), num_(static_cast<double>(v)) {}
    JsonValue(const std::string& v) : type_(Type::String), str_(v) {}
    JsonValue(const char* v) : type_(Type::String), str_(v) {}
    JsonValue(std::vector<JsonValue> v) : type_(Type::Array), arr_(std::move(v)) {}
    JsonValue(std::unordered_map<std::string, JsonValue> v) : type_(Type::Object), obj_(std::move(v)) {}

    Type type() const { return type_; }
    bool isNull() const { return type_ == Type::Null; }
    bool isBool() const { return type_ == Type::Bool; }
    bool isNumber() const { return type_ == Type::Number; }
    bool isString() const { return type_ == Type::String; }
    bool isArray() const { return type_ == Type::Array; }
    bool isObject() const { return type_ == Type::Object; }

    bool asBool() const { return bool_; }
    double asNumber() const { return num_; }
    int64_t asInt64() const { return static_cast<int64_t>(num_); }
    const std::string& asString() const { return str_; }
    const std::vector<JsonValue>& asArray() const { return arr_; }
    const std::unordered_map<std::string, JsonValue>& asObject() const { return obj_; }

    const JsonValue& at(const std::string& key) const {
        auto it = obj_.find(key);
        if (it == obj_.end()) throw std::runtime_error("key not found: " + key);
        return it->second;
    }

    bool has(const std::string& key) const {
        return obj_.find(key) != obj_.end();
    }

    JsonValue& operator[](const std::string& key) {
        return obj_[key];
    }

    const JsonValue& operator[](const std::string& key) const {
        return at(key);
    }

    void set(const std::string& key, JsonValue v) { obj_[key] = std::move(v); }

    static JsonValue makeObject() { return JsonValue(std::unordered_map<std::string, JsonValue>{}); }
    static JsonValue makeArray() { return JsonValue(std::vector<JsonValue>{}); }

private:
    Type type_;
    bool bool_ = false;
    double num_ = 0;
    std::string str_;
    std::vector<JsonValue> arr_;
    std::unordered_map<std::string, JsonValue> obj_;
};

std::string jsonSerialize(const JsonValue& v);
JsonValue jsonParse(const std::string& s);

} // namespace surfing
