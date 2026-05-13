"""
MySQL数据库模块
用于持久化预测数据
"""
import os
from datetime import datetime
from typing import Dict, Any, Optional, List
import aiomysql
import json


class DatabaseManager:
    """MySQL数据库管理器"""
    
    def __init__(self):
        # 数据库配置 (与Java服务共享)
        self.host = os.getenv("MYSQL_HOST", "localhost")
        self.port = int(os.getenv("MYSQL_PORT", "3306"))
        self.user = os.getenv("MYSQL_USER", "botter")
        self.password = os.getenv("MYSQL_PASSWORD", "password")
        self.database = os.getenv("MYSQL_DATABASE", "life-prediction")
        
        self.pool: Optional[aiomysql.Pool] = None
        self._initialized = False
    
    async def init(self):
        """初始化数据库连接池"""
        if self._initialized:
            return
        
        try:
            self.pool = await aiomysql.create_pool(
                host=self.host,
                port=self.port,
                user=self.user,
                password=self.password,
                db=self.database,
                charset='utf8mb4',
                autocommit=True,
                minsize=2,
                maxsize=10
            )
            
            # 创建表
            await self._create_tables()
            self._initialized = True
            print(f"[Database] 数据库连接成功: {self.host}:{self.port}/{self.database}")
            
        except Exception as e:
            print(f"[Database] 数据库连接失败: {e}")
            self._initialized = False
    
    async def close(self):
        """关闭数据库连接池"""
        if self.pool:
            self.pool.close()
            await self.pool.wait_closed()
            print("[Database] 数据库连接已关闭")
    
    async def _create_tables(self):
        """创建数据表"""
        create_prediction_log_sql = """
        CREATE TABLE IF NOT EXISTS prediction_log (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            user_id VARCHAR(64) COMMENT '用户ID',
            age INT NOT NULL COMMENT '年龄',
            age_group VARCHAR(10) NOT NULL COMMENT '年龄组',
            input_data JSON COMMENT '输入参数',
            predicted_lifespan DECIMAL(5,1) COMMENT '预测寿命',
            confidence DECIMAL(3,2) COMMENT '置信度',
            risk_level VARCHAR(50) COMMENT '风险等级',
            health_score INT COMMENT '健康评分',
            risk_factors JSON COMMENT '风险因素',
            suggestions JSON COMMENT '健康建议',
            model_version VARCHAR(20) COMMENT '模型版本',
            params_completeness VARCHAR(10) COMMENT '参数完整度',
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
            INDEX idx_user_id (user_id),
            INDEX idx_age_group (age_group),
            INDEX idx_created_at (created_at)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预测记录表';
        """
        
        create_daily_stats_sql = """
        CREATE TABLE IF NOT EXISTS prediction_daily_stats (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            stat_date DATE NOT NULL COMMENT '统计日期',
            age_group VARCHAR(10) NOT NULL COMMENT '年龄组',
            total_count INT DEFAULT 0 COMMENT '预测总数',
            avg_lifespan DECIMAL(5,1) COMMENT '平均预测寿命',
            avg_confidence DECIMAL(3,2) COMMENT '平均置信度',
            avg_health_score DECIMAL(5,2) COMMENT '平均健康评分',
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
            updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
            UNIQUE KEY uk_date_group (stat_date, age_group)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日统计表';
        """
        
        # 原始参数表 - 存储用户输入的原始健康数据
        create_raw_params_sql = """
        CREATE TABLE IF NOT EXISTS prediction_raw_params (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            prediction_id BIGINT COMMENT '关联预测记录ID',
            user_id VARCHAR(64) COMMENT '用户ID',
            age INT NOT NULL COMMENT '年龄',
            age_group VARCHAR(10) NOT NULL COMMENT '年龄组',
            
            -- 0-29岁参数
            parents_avg_age DECIMAL(5,1) COMMENT '父母平均寿命',
            grand_longevity TINYINT COMMENT '家族长寿史(0/1)',
            parents_education INT COMMENT '父母教育程度(0-10)',
            birth_health_score DECIMAL(3,1) COMMENT '出生健康评分(0-10)',
            current_education INT COMMENT '当前教育程度(0-10)',
            risk_taking_score INT COMMENT '冒险倾向(0-100)',
            mental_stability TINYINT COMMENT '心理稳定性(0/1)',
            
            -- 30-59岁参数
            smoking TINYINT COMMENT '是否吸烟(0/1)',
            smoking_years INT COMMENT '吸烟年数',
            sbp DECIMAL(5,1) COMMENT '收缩压(mmHg)',
            activity_level INT COMMENT '运动水平(0-100)',
            bmi DECIMAL(4,1) COMMENT 'BMI指数',
            waist_circum DECIMAL(5,1) COMMENT '腰围(cm)',
            drinking TINYINT COMMENT '是否饮酒(0/1)',
            alcohol_years INT COMMENT '饮酒年数',
            family_history TINYINT COMMENT '家族病史(0/1)',
            good_environment TINYINT COMMENT '居住环境良好(0/1)',
            stress_level INT COMMENT '压力水平(0-100)',
            
            -- 60+岁参数
            adl_score INT COMMENT 'ADL功能评分(0-4)',
            cognitive_impairment TINYINT COMMENT '认知障碍(0/1)',
            chronic_disease_count INT COMMENT '慢性病数量',
            
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
            INDEX idx_prediction_id (prediction_id),
            INDEX idx_user_id (user_id),
            INDEX idx_age_group (age_group),
            INDEX idx_created_at (created_at)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='原始参数表';
        """
        
        # 训练参数表 - 存储模型实际使用的特征值
        create_training_params_sql = """
        CREATE TABLE IF NOT EXISTS prediction_training_params (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            prediction_id BIGINT COMMENT '关联预测记录ID',
            age_group VARCHAR(10) NOT NULL COMMENT '年龄组',
            
            -- 0-29岁训练特征
            f_parents_avg_age DECIMAL(5,1) COMMENT '父母平均寿命',
            f_grand_longevity INT COMMENT '家族长寿史(0/1)',
            f_parents_education INT COMMENT '父母教育程度',
            f_birth_health_score DECIMAL(3,1) COMMENT '出生健康评分',
            f_current_education INT COMMENT '当前教育程度',
            f_risk_taking_score INT COMMENT '冒险倾向',
            f_mental_stability INT COMMENT '心理稳定性',
            
            -- 30-59岁训练特征
            f_smoking_flag INT COMMENT '吸烟标志',
            f_smoking_years INT COMMENT '吸烟年数',
            f_sbp DECIMAL(5,1) COMMENT '收缩压',
            f_activity_level INT COMMENT '运动水平',
            f_bmi DECIMAL(4,1) COMMENT 'BMI',
            f_waist_circum DECIMAL(5,1) COMMENT '腰围',
            f_alcohol_flag INT COMMENT '饮酒标志',
            f_alcohol_years INT COMMENT '饮酒年数',
            f_family_history INT COMMENT '家族病史',
            f_living_environment INT COMMENT '居住环境',
            f_stress_level INT COMMENT '压力水平',
            
            -- 60+岁训练特征
            f_adl INT COMMENT 'ADL评分',
            f_cognitive DECIMAL(3,1) COMMENT '认知评分',
            f_chronic INT COMMENT '慢性病数量',
            f_smoking INT COMMENT '吸烟状态',
            
            -- 预测结果
            predicted_lifespan DECIMAL(5,1) COMMENT '预测寿命',
            risk_score DECIMAL(6,3) COMMENT '风险评分',
            is_used_for_training TINYINT DEFAULT 0 COMMENT '是否已用于训练',
            
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
            INDEX idx_prediction_id (prediction_id),
            INDEX idx_age_group (age_group),
            INDEX idx_training_flag (is_used_for_training),
            INDEX idx_created_at (created_at)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练参数表';
        """
        
        # 模型训练记录表
        create_training_log_sql = """
        CREATE TABLE IF NOT EXISTS model_training_log (
            id BIGINT AUTO_INCREMENT PRIMARY KEY,
            age_group VARCHAR(10) NOT NULL COMMENT '年龄组',
            training_type VARCHAR(20) NOT NULL COMMENT '训练类型(initial/incremental)',
            sample_count INT COMMENT '样本数量',
            model_version VARCHAR(20) COMMENT '模型版本',
            training_params JSON COMMENT '训练参数',
            metrics JSON COMMENT '训练指标',
            duration_seconds INT COMMENT '训练耗时(秒)',
            status VARCHAR(20) COMMENT '状态(success/failed)',
            error_message TEXT COMMENT '错误信息',
            created_at DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
            INDEX idx_age_group (age_group),
            INDEX idx_training_type (training_type),
            INDEX idx_created_at (created_at)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='模型训练记录表';
        """
        
        async with self.pool.acquire() as conn:
            async with conn.cursor() as cursor:
                await cursor.execute(create_prediction_log_sql)
                await cursor.execute(create_daily_stats_sql)
                await cursor.execute(create_raw_params_sql)
                await cursor.execute(create_training_params_sql)
                await cursor.execute(create_training_log_sql)
                print("[Database] 数据表创建/检查完成")
    
    async def save_prediction(
        self,
        user_id: Optional[str],
        age: int,
        age_group: str,
        input_data: Dict[str, Any],
        prediction_result: Dict[str, Any]
    ) -> Optional[int]:
        """
        保存预测记录
        :return: 记录ID
        """
        if not self._initialized or not self.pool:
            return None
        
        try:
            sql = """
            INSERT INTO prediction_log 
            (user_id, age, age_group, input_data, predicted_lifespan, confidence, 
             risk_level, health_score, risk_factors, suggestions, model_version, params_completeness)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            """
            
            prediction = prediction_result.get("prediction", {})
            details = prediction_result.get("details", {})
            
            params = (
                user_id,
                age,
                age_group,
                json.dumps(input_data, ensure_ascii=False),
                prediction.get("predicted_lifespan"),
                prediction_result.get("confidence"),
                prediction.get("risk_level"),
                details.get("health_score"),
                json.dumps(details.get("risk_factors", []), ensure_ascii=False),
                json.dumps(details.get("suggestions", []), ensure_ascii=False),
                prediction_result.get("model_version"),
                details.get("params_completeness")
            )
            
            async with self.pool.acquire() as conn:
                async with conn.cursor() as cursor:
                    await cursor.execute(sql, params)
                    prediction_id = cursor.lastrowid
                    
                    # 保存原始参数
                    await self._save_raw_params(cursor, prediction_id, user_id, age, age_group, input_data)
                    
                    # 保存训练参数
                    await self._save_training_params(cursor, prediction_id, age_group, input_data, prediction_result)
                    
                    return prediction_id
                    
        except Exception as e:
            print(f"[Database] 保存预测记录失败: {e}")
            import traceback
            traceback.print_exc()
            return None
    
    async def _save_raw_params(
        self,
        cursor,
        prediction_id: int,
        user_id: Optional[str],
        age: int,
        age_group: str,
        input_data: Dict[str, Any]
    ):
        """保存原始参数"""
        sql = """
        INSERT INTO prediction_raw_params 
        (prediction_id, user_id, age, age_group,
         parents_avg_age, grand_longevity, parents_education, birth_health_score,
         current_education, risk_taking_score, mental_stability,
         smoking, smoking_years, sbp, activity_level, bmi, waist_circum,
         drinking, alcohol_years, family_history, good_environment, stress_level,
         adl_score, cognitive_impairment, chronic_disease_count)
        VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
        """
        
        params = (
            prediction_id,
            user_id,
            age,
            age_group,
            # 0-29岁参数
            input_data.get('parents_avg_age'),
            1 if input_data.get('grand_longevity') else 0 if 'grand_longevity' in input_data else None,
            input_data.get('parents_education'),
            input_data.get('birth_health_score'),
            input_data.get('current_education'),
            input_data.get('risk_taking_score'),
            1 if input_data.get('mental_stability') else 0 if 'mental_stability' in input_data else None,
            # 30-59岁参数
            1 if input_data.get('smoking') else 0 if 'smoking' in input_data else None,
            input_data.get('smoking_years'),
            input_data.get('sbp'),
            input_data.get('activity_level'),
            input_data.get('bmi'),
            input_data.get('waist_circum'),
            1 if input_data.get('drinking') else 0 if 'drinking' in input_data else None,
            input_data.get('alcohol_years'),
            1 if input_data.get('family_history') else 0 if 'family_history' in input_data else None,
            1 if input_data.get('good_environment') else 0 if 'good_environment' in input_data else None,
            input_data.get('stress_level'),
            # 60+岁参数
            input_data.get('adl_score'),
            1 if input_data.get('cognitive_impairment') else 0 if 'cognitive_impairment' in input_data else None,
            input_data.get('chronic_disease_count')
        )
        
        await cursor.execute(sql, params)
    
    async def _save_training_params(
        self,
        cursor,
        prediction_id: int,
        age_group: str,
        input_data: Dict[str, Any],
        prediction_result: Dict[str, Any]
    ):
        """保存训练参数（模型实际使用的特征值）"""
        prediction = prediction_result.get("prediction", {})
        
        if age_group == "0-29":
            sql = """
            INSERT INTO prediction_training_params 
            (prediction_id, age_group, f_parents_avg_age, f_grand_longevity, f_parents_education,
             f_birth_health_score, f_current_education, f_risk_taking_score, f_mental_stability,
             predicted_lifespan)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            """
            params = (
                prediction_id,
                age_group,
                input_data.get('parents_avg_age', 75),
                1 if input_data.get('grand_longevity', False) else 0,
                input_data.get('parents_education', 5),
                input_data.get('birth_health_score', 8),
                input_data.get('current_education', 5),
                input_data.get('risk_taking_score', 30),
                1 if input_data.get('mental_stability', True) else 0,
                prediction.get("predicted_lifespan")
            )
            
        elif age_group == "30-59":
            sql = """
            INSERT INTO prediction_training_params 
            (prediction_id, age_group, f_smoking_flag, f_smoking_years, f_sbp, f_activity_level,
             f_bmi, f_waist_circum, f_alcohol_flag, f_alcohol_years, f_family_history,
             f_living_environment, f_stress_level, predicted_lifespan, risk_score)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s)
            """
            params = (
                prediction_id,
                age_group,
                1 if input_data.get('smoking', False) else 0,
                input_data.get('smoking_years', 0),
                input_data.get('sbp', 120),
                input_data.get('activity_level', 50),
                input_data.get('bmi', 25),
                input_data.get('waist_circum', 80),
                1 if input_data.get('drinking', False) else 0,
                input_data.get('alcohol_years', 0),
                1 if input_data.get('family_history', False) else 0,
                1 if input_data.get('good_environment', True) else 0,
                input_data.get('stress_level', 30),
                prediction.get("predicted_lifespan"),
                prediction.get("risk_score")
            )
            
        else:  # 60+
            sql = """
            INSERT INTO prediction_training_params 
            (prediction_id, age_group, f_adl, f_cognitive, f_chronic, f_smoking,
             predicted_lifespan, risk_score)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
            """
            params = (
                prediction_id,
                age_group,
                input_data.get('adl_score', 0),
                1.5 if input_data.get('cognitive_impairment', False) else 0,
                input_data.get('chronic_disease_count', 0),
                1 if input_data.get('smoking', False) else 0,
                prediction.get("predicted_lifespan"),
                prediction.get("cox_risk_score")
            )
        
        await cursor.execute(sql, params)
    
    async def save_training_log(
        self,
        age_group: str,
        training_type: str,
        sample_count: int,
        model_version: str,
        training_params: Dict[str, Any],
        metrics: Dict[str, Any],
        duration_seconds: int,
        status: str,
        error_message: Optional[str] = None
    ) -> Optional[int]:
        """保存模型训练记录"""
        if not self._initialized or not self.pool:
            return None
        
        try:
            sql = """
            INSERT INTO model_training_log 
            (age_group, training_type, sample_count, model_version, training_params,
             metrics, duration_seconds, status, error_message)
            VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)
            """
            
            params = (
                age_group,
                training_type,
                sample_count,
                model_version,
                json.dumps(training_params, ensure_ascii=False),
                json.dumps(metrics, ensure_ascii=False),
                duration_seconds,
                status,
                error_message
            )
            
            async with self.pool.acquire() as conn:
                async with conn.cursor() as cursor:
                    await cursor.execute(sql, params)
                    return cursor.lastrowid
                    
        except Exception as e:
            print(f"[Database] 保存训练记录失败: {e}")
            return None
    
    async def get_training_params_for_model(
        self,
        age_group: str,
        days: int = 7,
        limit: int = 10000
    ) -> List[Dict[str, Any]]:
        """获取用于模型训练的参数数据"""
        if not self._initialized or not self.pool:
            return []
        
        try:
            sql = """
            SELECT * FROM prediction_training_params
            WHERE age_group = %s 
              AND created_at >= DATE_SUB(NOW(), INTERVAL %s DAY)
              AND is_used_for_training = 0
            ORDER BY created_at DESC
            LIMIT %s
            """
            
            async with self.pool.acquire() as conn:
                async with conn.cursor(aiomysql.DictCursor) as cursor:
                    await cursor.execute(sql, (age_group, days, limit))
                    results = await cursor.fetchall()
                    return [dict(row) for row in results]
                    
        except Exception as e:
            print(f"[Database] 获取训练参数失败: {e}")
            return []
    
    async def mark_training_params_used(self, ids: List[int]):
        """标记训练参数已使用"""
        if not self._initialized or not self.pool or not ids:
            return
        
        try:
            placeholders = ','.join(['%s'] * len(ids))
            sql = f"""
            UPDATE prediction_training_params 
            SET is_used_for_training = 1 
            WHERE id IN ({placeholders})
            """
            
            async with self.pool.acquire() as conn:
                async with conn.cursor() as cursor:
                    await cursor.execute(sql, ids)
                    print(f"[Database] 标记 {len(ids)} 条训练数据已使用")
                    
        except Exception as e:
            print(f"[Database] 标记训练数据失败: {e}")
    
    async def get_user_predictions(
        self, 
        user_id: str, 
        limit: int = 10
    ) -> List[Dict[str, Any]]:
        """获取用户的预测历史"""
        if not self._initialized or not self.pool:
            return []
        
        try:
            sql = """
            SELECT id, age, age_group, predicted_lifespan, confidence, 
                   risk_level, health_score, created_at
            FROM prediction_log 
            WHERE user_id = %s 
            ORDER BY created_at DESC 
            LIMIT %s
            """
            
            async with self.pool.acquire() as conn:
                async with conn.cursor(aiomysql.DictCursor) as cursor:
                    await cursor.execute(sql, (user_id, limit))
                    results = await cursor.fetchall()
                    return [dict(row) for row in results]
                    
        except Exception as e:
            print(f"[Database] 查询预测历史失败: {e}")
            return []
    
    async def get_daily_stats(self, date_str: Optional[str] = None) -> List[Dict[str, Any]]:
        """获取每日统计"""
        if not self._initialized or not self.pool:
            return []
        
        try:
            if date_str is None:
                date_str = datetime.now().strftime("%Y-%m-%d")
            
            sql = """
            SELECT age_group, total_count, avg_lifespan, avg_confidence, avg_health_score
            FROM prediction_daily_stats
            WHERE stat_date = %s
            """
            
            async with self.pool.acquire() as conn:
                async with conn.cursor(aiomysql.DictCursor) as cursor:
                    await cursor.execute(sql, (date_str,))
                    results = await cursor.fetchall()
                    return [dict(row) for row in results]
                    
        except Exception as e:
            print(f"[Database] 查询每日统计失败: {e}")
            return []
    
    async def update_daily_stats(self):
        """更新每日统计"""
        if not self._initialized or not self.pool:
            return
        
        try:
            today = datetime.now().strftime("%Y-%m-%d")
            
            sql = """
            INSERT INTO prediction_daily_stats 
            (stat_date, age_group, total_count, avg_lifespan, avg_confidence, avg_health_score)
            SELECT 
                DATE(created_at) as stat_date,
                age_group,
                COUNT(*) as total_count,
                AVG(predicted_lifespan) as avg_lifespan,
                AVG(confidence) as avg_confidence,
                AVG(health_score) as avg_health_score
            FROM prediction_log
            WHERE DATE(created_at) = %s
            GROUP BY DATE(created_at), age_group
            ON DUPLICATE KEY UPDATE
                total_count = VALUES(total_count),
                avg_lifespan = VALUES(avg_lifespan),
                avg_confidence = VALUES(avg_confidence),
                avg_health_score = VALUES(avg_health_score)
            """
            
            async with self.pool.acquire() as conn:
                async with conn.cursor() as cursor:
                    await cursor.execute(sql, (today,))
                    print(f"[Database] 每日统计更新完成: {today}")
                    
        except Exception as e:
            print(f"[Database] 更新每日统计失败: {e}")
    
    async def get_training_data(self, age_group: str, days: int = 7) -> List[Dict[str, Any]]:
        """获取用于增量训练的数据"""
        if not self._initialized or not self.pool:
            return []
        
        try:
            sql = """
            SELECT input_data, predicted_lifespan
            FROM prediction_log
            WHERE age_group = %s 
              AND created_at >= DATE_SUB(NOW(), INTERVAL %s DAY)
              AND predicted_lifespan IS NOT NULL
            """
            
            async with self.pool.acquire() as conn:
                async with conn.cursor(aiomysql.DictCursor) as cursor:
                    await cursor.execute(sql, (age_group, days))
                    results = await cursor.fetchall()
                    return [dict(row) for row in results]
                    
        except Exception as e:
            print(f"[Database] 获取训练数据失败: {e}")
            return []


# 全局数据库管理器实例
db_manager = DatabaseManager()
