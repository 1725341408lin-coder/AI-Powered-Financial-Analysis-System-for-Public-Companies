# -*- coding: utf-8 -*-
"""从 MySQL8.sql 解析 CREATE TABLE，生成 29 个 Lombok 实体 + MyBatis Mapper 接口 + XML。

用法：python gen_java.py
输出：
  backend/src/main/java/com/financial/analysis/domain/*.java
  backend/src/main/java/com/financial/analysis/mapper/*.java
  backend/src/main/resources/mapper/*.xml
"""
import os
import re

HERE = os.path.dirname(os.path.abspath(__file__))      # 02_设计文档/生成脚本
DOCS = os.path.dirname(HERE)                          # 02_设计文档
REPO = os.path.dirname(DOCS)                          # 实训 根目录
SQL = os.path.join(DOCS, "数据库设计成果", "基于AI智能体的上市公司财务分析系统_MySQL8.sql")
SRC_MAIN = os.path.join(REPO, "05_源代码", "backend", "src", "main")
DOMAIN = os.path.join(SRC_MAIN, "java", "com", "financial", "analysis", "domain")
MAPPER = os.path.join(SRC_MAIN, "java", "com", "financial", "analysis", "mapper")
XMLDIR = os.path.join(SRC_MAIN, "resources", "mapper")

TYPE_MAP = {
    "BIGINT": "Long",
    "INT": "Integer",
    "SMALLINT": "Integer",
    "TINYINT": "Integer",
    "DECIMAL": "java.math.BigDecimal",
    "DATE": "java.time.LocalDate",
    "DATETIME": "java.time.LocalDateTime",
    "TIMESTAMP": "java.time.LocalDateTime",
    "VARCHAR": "String",
    "CHAR": "String",
    "TEXT": "String",
    "JSON": "String",
    "FLOAT": "Double",
    "DOUBLE": "Double",
}


def snake_to_camel(s):
    parts = s.split("_")
    return parts[0] + "".join(p.capitalize() for p in parts[1:])


def to_class_name(table):
    return "".join(p.capitalize() for p in table.split("_"))


def java_type(col_type):
    t = col_type.split("(")[0].upper()
    return TYPE_MAP.get(t, "String")


def jdbc_type(col_type):
    t = col_type.split("(")[0].upper()
    if t == "DECIMAL":
        return "DECIMAL"
    if t == "DATE":
        return "DATE"
    if t in ("DATETIME", "TIMESTAMP"):
        return "TIMESTAMP"
    if t in ("BIGINT", "INT", "SMALLINT", "TINYINT"):
        return "NUMERIC"
    return "VARCHAR"


def parse_create_table(sql_text):
    tables = {}
    pattern = re.compile(
        r"CREATE TABLE `(?P<name>\w+)`\s*\((?P<body>.*?)\)\s*ENGINE=",
        re.S,
    )
    for m in pattern.finditer(sql_text):
        name = m.group("name")
        body = m.group("body")
        cols = []
        pk = None
        auto_inc = set()
        db_default = set()
        # 先抓独立 PRIMARY KEY (`col`) 行
        pkm = re.search(r"PRIMARY KEY\s*\(`(?P<col>\w+)`\)", body)
        if pkm:
            pk = pkm.group("col")
        for line in body.splitlines():
            line = line.strip().rstrip(",")
            fm = re.match(r"`(?P<col>\w+)`\s+(?P<type>[\w]+(?:\([^)]*\))?)", line)
            if not fm:
                continue
            col = fm.group("col")
            col_type = fm.group("type")
            if "AUTO_INCREMENT" in line:
                auto_inc.add(col)
            if "DEFAULT CURRENT_TIMESTAMP" in line:
                db_default.add(col)
            cm = re.search(r"COMMENT\s+'([^']*)'", line)
            comment = cm.group(1) if cm else ""
            cols.append((col, col_type, comment))
        # 无独立 PRIMARY KEY 行时，回退到 AUTO_INCREMENT 或首 _id 列
        if pk is None:
            for col, ctype, _ in cols:
                if col in auto_inc or col.endswith("_id"):
                    pk = col
                    break
        if cols:
            tables[name] = (cols, pk, auto_inc, db_default)
    return tables


def camel_col(col):
    return snake_to_camel(col)


def gen_entity(table, cols):
    cls = to_class_name(table)
    lines = [
        "package com.financial.analysis.domain;",
        "",
        "import lombok.Data;",
        "",
        "/**",
        f" * 实体：{table}",
        " */",
        "@Data",
        f"public class {cls} {{",
        "",
    ]
    for col, ctype, comment in cols:
        if comment:
            lines.append(f"    /** {comment} */")
        lines.append(f"    private {java_type(ctype)} {camel_col(col)};")
    lines.append("}")
    return "\n".join(lines) + "\n"


def gen_mapper(table, cols, pk):
    cls = to_class_name(table)
    pk_camel = camel_col(pk) if pk else "id"
    pk_type = "Long"
    if pk:
        pk_type = java_type(next(ct for c, ct, _ in cols if c == pk))
    lines = [
        "package com.financial.analysis.mapper;",
        "",
        "import com.financial.analysis.domain." + cls + ";",
        "import org.apache.ibatis.annotations.Mapper;",
        "import org.apache.ibatis.annotations.Param;",
        "",
        "import java.util.List;",
        "",
        "@Mapper",
        f"public interface {cls}Mapper {{",
        "",
        f"    int insert({cls} record);",
        "",
        f"    int updateById({cls} record);",
        "",
        f"    int deleteById(@Param(\"id\") {pk_type} {pk_camel});",
        "",
        f"    {cls} selectById(@Param(\"id\") {pk_type} {pk_camel});",
        "",
        f"    List<{cls}> selectList({cls} record);",
        "",
        f"    long count({cls} record);",
        "",
        "}",
    ]
    return "\n".join(lines) + "\n"


def gen_xml(table, cols, pk, auto_inc, db_default):
    cls = to_class_name(table)
    ns = f"com.financial.analysis.mapper.{cls}Mapper"
    pk_col = pk
    pk_camel = camel_col(pk) if pk else "id"

    # insert 列：排除自增主键与带数据库默认值的列（created_at/updated_at 等）
    insert_cols = [c for c, _, _ in cols if c not in auto_inc and c not in db_default]
    all_cols = cols

    # 动态 insert：仅写入非空字段，未赋值列交由数据库 DEFAULT 生效
    ins_cols_xml = "\n            ".join(f'<if test="{camel_col(c)} != null">`{c}`,</if>' for c in insert_cols)
    ins_vals_xml = "\n            ".join(f'<if test="{camel_col(c)} != null">#{{{camel_col(c)}}},</if>' for c in insert_cols)
    if not insert_cols:
        ins_cols_xml = "`dummy`"
        ins_vals_xml = "#{dummy}"

    col_map = "\n        ".join(
        f'<result column="{c}" property="{camel_col(c)}" jdbcType="{jdbc_type(t)}"/>'
        for c, t, _ in all_cols
    )
    base_cols = ",\n        ".join(f"`{c}`" for c, _, _ in all_cols)

    # 动态 where
    where_parts = []
    for c, t, _ in all_cols:
        if c == pk_col:
            continue
        where_parts.append(
            f'        <if test="{camel_col(c)} != null"> AND `{c}` = #{{{camel_col(c)}}}</if>'
        )
    dynamic_where = "\n".join(where_parts)

    # 动态 set
    set_parts = []
    for c, t, _ in all_cols:
        if c == pk_col:
            continue
        set_parts.append(
            f'        <if test="{camel_col(c)} != null">`{c}` = #{{{camel_col(c)}}},</if>'
        )
    dynamic_set = "\n".join(set_parts)

    gen_key_attr = f' useGeneratedKeys="true" keyProperty="{camel_col(pk_col)}"' if (pk_col and pk_col in auto_inc) else ""

    xml = f'''<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
        "http://mybatis.org/dtd/mybatis-3-mapper.dtd">
<mapper namespace="{ns}">

    <resultMap id="BaseResultMap" type="{cls}">
{col_map}
    </resultMap>

    <sql id="Base_Column_List">
        {base_cols}
    </sql>

    <insert id="insert" parameterType="{cls}"{gen_key_attr}>
        INSERT INTO `{table}`
        <trim prefix="(" suffix=")" suffixOverrides=",">
            {ins_cols_xml}
        </trim>
        <trim prefix="VALUES (" suffix=")" suffixOverrides=",">
            {ins_vals_xml}
        </trim>
    </insert>

    <update id="updateById" parameterType="{cls}">
        UPDATE `{table}`
        <set>
{dynamic_set}
        </set>
        WHERE `{pk_col}` = #{{{pk_camel}}}
    </update>

    <delete id="deleteById">
        DELETE FROM `{table}` WHERE `{pk_col}` = #{{id}}
    </delete>

    <select id="selectById" resultMap="BaseResultMap">
        SELECT <include refid="Base_Column_List"/>
        FROM `{table}`
        WHERE `{pk_col}` = #{{id}}
    </select>

    <select id="selectList" parameterType="{cls}" resultMap="BaseResultMap">
        SELECT <include refid="Base_Column_List"/>
        FROM `{table}`
        <where>
{dynamic_where}
        </where>
    </select>

    <select id="count" parameterType="{cls}" resultType="long">
        SELECT COUNT(*)
        FROM `{table}`
        <where>
{dynamic_where}
        </where>
    </select>

</mapper>
'''
    return xml


def main():
    with open(SQL, encoding="utf-8") as f:
        sql = f.read()
    tables = parse_create_table(sql)
    os.makedirs(DOMAIN, exist_ok=True)
    os.makedirs(MAPPER, exist_ok=True)
    os.makedirs(XMLDIR, exist_ok=True)
    ec = mc = xc = 0
    for table, (cols, pk, auto_inc, db_default) in tables.items():
        cls = to_class_name(table)
        with open(os.path.join(DOMAIN, cls + ".java"), "w", encoding="utf-8") as f:
            f.write(gen_entity(table, cols))
        ec += 1
        with open(os.path.join(MAPPER, cls + "Mapper.java"), "w", encoding="utf-8") as f:
            f.write(gen_mapper(table, cols, pk))
        mc += 1
        with open(os.path.join(XMLDIR, cls + "Mapper.xml"), "w", encoding="utf-8") as f:
            f.write(gen_xml(table, cols, pk, auto_inc, db_default))
        xc += 1
    print(f"generated {ec} entities + {mc} mappers + {xc} xml")


if __name__ == "__main__":
    main()
