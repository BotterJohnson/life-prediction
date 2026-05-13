"""
Nacos服务注册模块
使用HTTP API直接与Nacos交互，避免SDK兼容性问题
"""
import socket
import threading
import time
import httpx
from ..config import settings


class NacosService:
    """Nacos客户端封装 - 基于HTTP API"""
    
    def __init__(self):
        self.server_addr = settings.NACOS_SERVER
        self.namespace = settings.NACOS_NAMESPACE if settings.NACOS_NAMESPACE != "public" else ""
        self.group = settings.NACOS_GROUP
        self.username = settings.NACOS_USERNAME
        self.password = settings.NACOS_PASSWORD
        self.service_name = settings.APP_NAME
        self.ip = self._get_local_ip()
        self.port = settings.APP_PORT
        self._heartbeat_thread = None
        self._running = False
        self._access_token = None
    
    def _get_local_ip(self) -> str:
        """获取本机IP"""
        try:
            s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
            s.connect(("8.8.8.8", 80))
            ip = s.getsockname()[0]
            s.close()
            return ip
        except Exception:
            return "127.0.0.1"
    
    def _get_base_url(self) -> str:
        """获取Nacos基础URL"""
        if not self.server_addr.startswith("http"):
            return f"http://{self.server_addr}"
        return self.server_addr
    
    def _login(self) -> bool:
        """登录获取token"""
        try:
            url = f"{self._get_base_url()}/nacos/v1/auth/login"
            response = httpx.post(url, data={
                "username": self.username,
                "password": self.password
            }, timeout=10)
            if response.status_code == 200:
                data = response.json()
                self._access_token = data.get("accessToken")
                print(f"[Nacos] 登录成功")
                return True
            else:
                print(f"[Nacos] 登录失败: {response.text}")
                return False
        except Exception as e:
            print(f"[Nacos] 登录异常: {e}")
            return False
    
    def _get_params(self) -> dict:
        """获取通用参数"""
        params = {}
        if self._access_token:
            params["accessToken"] = self._access_token
        if self.namespace:
            params["namespaceId"] = self.namespace
        return params
    
    def register(self) -> bool:
        """注册服务"""
        # 先登录
        if not self._login():
            print("[Nacos] 跳过登录，尝试直接注册...")
        
        try:
            url = f"{self._get_base_url()}/nacos/v1/ns/instance"
            params = self._get_params()
            params.update({
                "serviceName": self.service_name,
                "ip": self.ip,
                "port": self.port,
                "groupName": self.group,
                "healthy": "true",
                "enabled": "true",
                "ephemeral": "true",
                "metadata": '{"preserved.register.source":"PYTHON","version":"1.0.0"}'
            })
            
            response = httpx.post(url, params=params, timeout=10)
            if response.status_code == 200 and response.text == "ok":
                print(f"[Nacos] 服务注册成功: {self.service_name} -> {self.ip}:{self.port}")
                self._start_heartbeat()
                return True
            else:
                print(f"[Nacos] 服务注册失败: {response.text}")
                return False
        except Exception as e:
            print(f"[Nacos] 服务注册异常: {e}")
            return False
    
    def _start_heartbeat(self):
        """启动心跳线程"""
        self._running = True
        self._heartbeat_thread = threading.Thread(target=self._heartbeat_loop, daemon=True)
        self._heartbeat_thread.start()
        print("[Nacos] 心跳线程已启动")
    
    def _heartbeat_loop(self):
        """心跳循环"""
        while self._running:
            try:
                url = f"{self._get_base_url()}/nacos/v1/ns/instance/beat"
                params = self._get_params()
                params.update({
                    "serviceName": self.service_name,
                    "ip": self.ip,
                    "port": self.port,
                    "groupName": self.group,
                    "ephemeral": "true"
                })
                
                response = httpx.put(url, params=params, timeout=5)
                if response.status_code != 200:
                    print(f"[Nacos] 心跳失败: {response.text}")
            except Exception as e:
                print(f"[Nacos] 心跳异常: {e}")
            time.sleep(5)
    
    def deregister(self):
        """注销服务"""
        self._running = False
        try:
            url = f"{self._get_base_url()}/nacos/v1/ns/instance"
            params = self._get_params()
            params.update({
                "serviceName": self.service_name,
                "ip": self.ip,
                "port": self.port,
                "groupName": self.group,
                "ephemeral": "true"
            })
            
            response = httpx.delete(url, params=params, timeout=10)
            if response.status_code == 200:
                print(f"[Nacos] 服务注销成功: {self.service_name}")
            else:
                print(f"[Nacos] 服务注销失败: {response.text}")
        except Exception as e:
            print(f"[Nacos] 服务注销异常: {e}")


# 全局Nacos客户端实例
nacos_client = NacosService()
