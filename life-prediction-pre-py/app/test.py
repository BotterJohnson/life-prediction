from typing import List


class Solution:
    def maxProfit(self, prices: List[int]) -> int:
        # n = len(prices)
        # if n <= 1:
        #     return 0
        # ans = 0
        # def dfs(start , states , profit):
        #     if start >= n:
        #         return  max(ans , profit)
        #     dfs(start+1 , states , profit)
        #
        #     if states == 0 :
        #         dfs(start+1 , 1 , profit - prices[start])
        #     else :
        #         dfs(start+1 , 0 , profit+prices[start])
        # return dfs(0 , 0 , 0)
        n = len(prices)
        if n <= 1:
            return 0
        def dfs(start, states, profit):
            if start >= n:
                return profit
            option1 = dfs(start + 1, states, profit)
            if states == 0:
                option2 = dfs(start + 1, 1, profit - prices[start])
            else:
                option2 = dfs(start + 1, 0, profit + prices[start])
            return max(option1, option2)

        # 初始状态：第0天，不持有股票（states=0），初始利润0
        return dfs(0, 0, 0)


print(Solution().maxProfit([7, 1, 5, 3, 6, 4]))